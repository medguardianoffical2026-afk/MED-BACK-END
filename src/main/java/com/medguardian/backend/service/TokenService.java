package com.medguardian.backend.service;

import com.medguardian.backend.config.AuthProperties;
import com.medguardian.backend.entity.AuthToken;
import com.medguardian.backend.entity.User;
import com.medguardian.backend.exception.InvalidTokenException;
import com.medguardian.backend.repository.AuthTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

@Service
public class TokenService {

	private static final int TOKEN_BYTE_LENGTH = 32;
	private static final String BEARER_PREFIX = "Bearer ";

	private final AuthTokenRepository authTokenRepository;
	private final Duration tokenTtl;
	private final Clock clock;
	private final SecureRandom secureRandom = new SecureRandom();

	public TokenService(AuthTokenRepository authTokenRepository, AuthProperties authProperties, Clock clock) {
		this.authTokenRepository = authTokenRepository;
		this.tokenTtl = Duration.ofHours(authProperties.tokenTtlHours());
		this.clock = clock;
	}

	@Transactional
	public AuthToken issueToken(User user) {
		Instant now = Instant.now(clock);
		Instant expiresAt = now.plus(tokenTtl);
		AuthToken authToken = new AuthToken(generateRawToken(), user, now, expiresAt);
		return authTokenRepository.save(authToken);
	}

	@Transactional(readOnly = true)
	public AuthToken validateToken(String rawToken) {
		if (rawToken == null || rawToken.isBlank()) {
			throw new InvalidTokenException("Authentication token is missing");
		}

		AuthToken authToken = authTokenRepository.findByTokenWithUser(rawToken.trim())
				.orElseThrow(() -> new InvalidTokenException("Invalid authentication token"));

		if (authToken.isRevoked()) {
			throw new InvalidTokenException("Authentication token has been revoked");
		}

		if (!Instant.now(clock).isBefore(authToken.getExpiresAt())) {
			throw new InvalidTokenException("Authentication token has expired");
		}

		return authToken;
	}

	@Transactional
	public void revokeToken(String rawToken) {
		if (rawToken == null || rawToken.isBlank()) {
			return;
		}
		authTokenRepository.findByToken(rawToken.trim()).ifPresent(token -> {
			token.setRevoked(true);
			authTokenRepository.save(token);
		});
	}

	public String extractBearerToken(String authorizationHeader) {
		if (authorizationHeader == null || authorizationHeader.length() <= BEARER_PREFIX.length()) {
			throw new InvalidTokenException("Missing Authorization Bearer token");
		}
		if (!authorizationHeader.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
			throw new InvalidTokenException("Authorization header must use Bearer scheme");
		}
		String token = authorizationHeader.substring(BEARER_PREFIX.length()).trim();
		if (token.isEmpty()) {
			throw new InvalidTokenException("Missing Authorization Bearer token");
		}
		return token;
	}

	private String generateRawToken() {
		byte[] randomBytes = new byte[TOKEN_BYTE_LENGTH];
		secureRandom.nextBytes(randomBytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
	}
}
