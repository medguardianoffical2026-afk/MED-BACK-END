package com.medguardian.backend.service;

import com.medguardian.backend.config.AuthProperties;
import com.medguardian.backend.entity.AuthToken;
import com.medguardian.backend.entity.User;
import com.medguardian.backend.exception.InvalidTokenException;
import com.medguardian.backend.repository.AuthTokenRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TokenServiceTest {

	@Mock
	private AuthTokenRepository authTokenRepository;

	@Test
	void issueToken_setsExpirationExactlyFourteenHoursAfterCreation() {
		Instant fixedNow = Instant.parse("2026-12-29T10:00:00Z");
		Clock fixedClock = Clock.fixed(fixedNow, ZoneOffset.UTC);
		TokenService tokenService = new TokenService(authTokenRepository, new AuthProperties(14), fixedClock);
		User user = new User("Balaji Kumar", "balaji@example.com", "hashed");

		when(authTokenRepository.save(any(AuthToken.class))).thenAnswer(inv -> inv.getArgument(0));

		AuthToken issued = tokenService.issueToken(user);

		ArgumentCaptor<AuthToken> captor = ArgumentCaptor.forClass(AuthToken.class);
		verify(authTokenRepository).save(captor.capture());

		AuthToken saved = captor.getValue();
		assertThat(issued.getToken()).isNotBlank().hasSizeGreaterThanOrEqualTo(43);
		assertThat(saved.getCreatedAt()).isEqualTo(fixedNow);
		assertThat(saved.getExpiresAt()).isEqualTo(fixedNow.plus(Duration.ofHours(14)));
		assertThat(saved.isRevoked()).isFalse();
	}

	@Test
	void validateToken_allowsTokenJustBeforeFourteenHours() {
		Instant createdAt = Instant.parse("2026-12-29T10:00:00Z");
		Instant expiresAt = createdAt.plus(Duration.ofHours(14));
		Instant justBeforeExpiry = expiresAt.minusSeconds(1);

		TokenService tokenService = new TokenService(
				authTokenRepository,
				new AuthProperties(14),
				Clock.fixed(justBeforeExpiry, ZoneOffset.UTC)
		);
		User user = new User("Balaji Kumar", "balaji@example.com", "hashed");
		AuthToken authToken = new AuthToken("valid-token", user, createdAt, expiresAt);

		when(authTokenRepository.findByTokenWithUser("valid-token")).thenReturn(Optional.of(authToken));

		AuthToken result = tokenService.validateToken("valid-token");
		assertThat(result).isSameAs(authToken);
	}

	@Test
	void validateToken_rejectsTokenAtExactFourteenHourBoundary() {
		Instant createdAt = Instant.parse("2026-12-29T10:00:00Z");
		Instant expiresAt = createdAt.plus(Duration.ofHours(14));

		TokenService tokenService = new TokenService(
				authTokenRepository,
				new AuthProperties(14),
				Clock.fixed(expiresAt, ZoneOffset.UTC)
		);
		User user = new User("Balaji Kumar", "balaji@example.com", "hashed");
		AuthToken authToken = new AuthToken("expired-token", user, createdAt, expiresAt);

		when(authTokenRepository.findByTokenWithUser("expired-token")).thenReturn(Optional.of(authToken));

		assertThatThrownBy(() -> tokenService.validateToken("expired-token"))
				.isInstanceOf(InvalidTokenException.class)
				.hasMessageContaining("expired");
	}

	@Test
	void validateToken_rejectsRevokedToken() {
		Instant now = Instant.parse("2026-12-29T12:00:00Z");
		TokenService tokenService = new TokenService(
				authTokenRepository,
				new AuthProperties(14),
				Clock.fixed(now, ZoneOffset.UTC)
		);
		User user = new User("Balaji Kumar", "balaji@example.com", "hashed");
		AuthToken authToken = new AuthToken("revoked-token", user, now, now.plus(Duration.ofHours(14)));
		authToken.setRevoked(true);

		when(authTokenRepository.findByTokenWithUser("revoked-token")).thenReturn(Optional.of(authToken));

		assertThatThrownBy(() -> tokenService.validateToken("revoked-token"))
				.isInstanceOf(InvalidTokenException.class)
				.hasMessageContaining("revoked");
	}

	@Test
	void validateToken_rejectsUnknownToken() {
		TokenService tokenService = new TokenService(
				authTokenRepository,
				new AuthProperties(14),
				Clock.systemUTC()
		);
		when(authTokenRepository.findByTokenWithUser("unknown")).thenReturn(Optional.empty());

		assertThatThrownBy(() -> tokenService.validateToken("unknown"))
				.isInstanceOf(InvalidTokenException.class)
				.hasMessageContaining("Invalid");
	}

	@Test
	void extractBearerToken_parsesValidHeaderAndRejectsInvalidHeaders() {
		TokenService tokenService = new TokenService(
				authTokenRepository,
				new AuthProperties(14),
				Clock.systemUTC()
		);

		assertThat(tokenService.extractBearerToken("Bearer abc123")).isEqualTo("abc123");
		assertThatThrownBy(() -> tokenService.extractBearerToken(null))
				.isInstanceOf(InvalidTokenException.class);
		assertThatThrownBy(() -> tokenService.extractBearerToken("Basic abc123"))
				.isInstanceOf(InvalidTokenException.class);
		assertThatThrownBy(() -> tokenService.extractBearerToken("Bearer   "))
				.isInstanceOf(InvalidTokenException.class);
	}
}
