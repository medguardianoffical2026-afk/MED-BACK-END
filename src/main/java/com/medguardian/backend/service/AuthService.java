package com.medguardian.backend.service;

import com.medguardian.backend.dto.LoginRequest;
import com.medguardian.backend.dto.LoginResponse;
import com.medguardian.backend.dto.RegisterRequest;
import com.medguardian.backend.dto.RegisterResponse;
import com.medguardian.backend.entity.AuthToken;
import com.medguardian.backend.entity.User;
import com.medguardian.backend.exception.DuplicateEmailException;
import com.medguardian.backend.exception.InvalidCredentialsException;
import com.medguardian.backend.exception.PasswordMismatchException;
import com.medguardian.backend.external.EmailNotificationClient;
import com.medguardian.backend.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

	private static final Logger log = LoggerFactory.getLogger(AuthService.class);

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final TokenService tokenService;
	private final EmailNotificationClient emailNotificationClient;

	public AuthService(
			UserRepository userRepository,
			PasswordEncoder passwordEncoder,
			TokenService tokenService,
			EmailNotificationClient emailNotificationClient
	) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.tokenService = tokenService;
		this.emailNotificationClient = emailNotificationClient;
	}

	@Transactional
	public RegisterResponse register(RegisterRequest request) {
		if (!request.password().equals(request.confirmPassword())) {
			throw new PasswordMismatchException("Password and confirmPassword do not match");
		}

		String normalizedEmail = normalizeEmail(request.email());
		if (userRepository.existsByEmail(normalizedEmail)) {
			throw new DuplicateEmailException("An account with this email already exists");
		}

		String passwordHash = passwordEncoder.encode(request.password());
		User user = new User(request.fullName().trim(), normalizedEmail, passwordHash);
		User savedUser = userRepository.save(user);

		sendWelcomeEmailSafely(savedUser);

		return RegisterResponse.success(savedUser.getId(), savedUser.getFullName(), savedUser.getEmail());
	}

	@Transactional
	public LoginResponse login(LoginRequest request) {
		String normalizedEmail = normalizeEmail(request.email());
		User user = userRepository.findByEmail(normalizedEmail)
				.orElseThrow(InvalidCredentialsException::new);

		if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
			throw new InvalidCredentialsException();
		}

		AuthToken authToken = tokenService.issueToken(user);

		return LoginResponse.success(
				authToken.getToken(),
				authToken.getExpiresAt(),
				user.getFullName(),
				user.getEmail()
		);
	}

	private void sendWelcomeEmailSafely(User user) {
		try {
			emailNotificationClient.sendWelcomeEmail(user.getEmail(), user.getFullName());
		} catch (RuntimeException ex) {
			log.warn("Failed to dispatch welcome email for user id={}: {}", user.getId(), ex.getMessage());
		}
	}

	private static String normalizeEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}
}
