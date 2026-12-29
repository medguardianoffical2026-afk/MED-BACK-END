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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.lang.reflect.Field;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

	@Mock
	private UserRepository userRepository;

	@Mock
	private TokenService tokenService;

	@Mock
	private EmailNotificationClient emailNotificationClient;

	private PasswordEncoder passwordEncoder;
	private AuthService authService;

	@BeforeEach
	void setUp() {
		passwordEncoder = new BCryptPasswordEncoder();
		authService = new AuthService(userRepository, passwordEncoder, tokenService, emailNotificationClient);
	}

	@Test
	void register_hashesPasswordWithBCryptAndNormalizesEmail() {
		RegisterRequest request = new RegisterRequest("  Balaji Kumar ", "Balaji@Example.COM", "SecurePass123", "SecurePass123");

		when(userRepository.existsByEmail("balaji@example.com")).thenReturn(false);
		when(userRepository.save(any(User.class))).thenAnswer(inv -> {
			User saved = inv.getArgument(0);
			setField(saved, "id", 42L);
			return saved;
		});

		RegisterResponse response = authService.register(request);

		ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
		verify(userRepository).save(userCaptor.capture());
		User persisted = userCaptor.getValue();

		assertThat(persisted.getFullName()).isEqualTo("Balaji Kumar");
		assertThat(persisted.getEmail()).isEqualTo("balaji@example.com");
		assertThat(persisted.getPasswordHash()).isNotEqualTo("SecurePass123");
		assertThat(passwordEncoder.matches("SecurePass123", persisted.getPasswordHash())).isTrue();

		assertThat(response.status()).isEqualTo("SUCCESS");
		assertThat(response.id()).isEqualTo(42L);
		assertThat(response.fullName()).isEqualTo("Balaji Kumar");
		assertThat(response.email()).isEqualTo("balaji@example.com");

		verify(emailNotificationClient).sendWelcomeEmail("balaji@example.com", "Balaji Kumar");
	}

	@Test
	void register_throwsPasswordMismatchExceptionWhenPasswordsDiffer() {
		RegisterRequest request = new RegisterRequest("Balaji", "balaji@example.com", "SecurePass123", "DifferentPass123");

		assertThatThrownBy(() -> authService.register(request))
				.isInstanceOf(PasswordMismatchException.class)
				.hasMessageContaining("do not match");

		verifyNoInteractions(userRepository, tokenService, emailNotificationClient);
	}

	@Test
	void register_throwsDuplicateEmailExceptionWhenEmailExists() {
		RegisterRequest request = new RegisterRequest("Balaji", "balaji@example.com", "SecurePass123", "SecurePass123");
		when(userRepository.existsByEmail("balaji@example.com")).thenReturn(true);

		assertThatThrownBy(() -> authService.register(request))
				.isInstanceOf(DuplicateEmailException.class)
				.hasMessageContaining("already exists");

		verifyNoInteractions(tokenService, emailNotificationClient);
	}

	@Test
	void login_returnsTokenAndUserInfoOnValidCredentials() {
		String hash = passwordEncoder.encode("SecurePass123");
		User user = new User("Balaji Kumar", "balaji@example.com", hash);
		Instant now = Instant.parse("2026-12-29T10:00:00Z");
		Instant expiresAt = now.plus(Duration.ofHours(14));
		AuthToken token = new AuthToken("secure-random-token", user, now, expiresAt);

		when(userRepository.findByEmail("balaji@example.com")).thenReturn(Optional.of(user));
		when(tokenService.issueToken(user)).thenReturn(token);

		LoginResponse response = authService.login(new LoginRequest("BALAJI@example.com", "SecurePass123"));

		assertThat(response.status()).isEqualTo("SUCCESS");
		assertThat(response.message()).isEqualTo("Login successful");
		assertThat(response.token()).isEqualTo("secure-random-token");
		assertThat(response.expiresAt()).isEqualTo(expiresAt);
		assertThat(response.fullName()).isEqualTo("Balaji Kumar");
		assertThat(response.email()).isEqualTo("balaji@example.com");
	}

	@Test
	void login_throwsInvalidCredentialsOnWrongPasswordOrUnknownEmail() {
		User user = new User("Balaji Kumar", "balaji@example.com", passwordEncoder.encode("SecurePass123"));
		when(userRepository.findByEmail("balaji@example.com")).thenReturn(Optional.of(user));
		when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

		assertThatThrownBy(() -> authService.login(new LoginRequest("balaji@example.com", "WrongPass")))
				.isInstanceOf(InvalidCredentialsException.class)
				.hasMessage("Invalid email or password");

		assertThatThrownBy(() -> authService.login(new LoginRequest("missing@example.com", "SecurePass123")))
				.isInstanceOf(InvalidCredentialsException.class)
				.hasMessage("Invalid email or password");

		verifyNoInteractions(tokenService);
	}

	private static void setField(Object target, String name, Object value) {
		try {
			Field field = target.getClass().getDeclaredField(name);
			field.setAccessible(true);
			field.set(target, value);
		} catch (ReflectiveOperationException e) {
			throw new RuntimeException(e);
		}
	}
}
