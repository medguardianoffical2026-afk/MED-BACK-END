package com.medguardian.backend.controller;

import com.medguardian.backend.config.BearerTokenAuthenticationFilter;
import com.medguardian.backend.config.RestAccessDeniedHandler;
import com.medguardian.backend.config.RestAuthenticationEntryPoint;
import com.medguardian.backend.config.SecurityConfig;
import com.medguardian.backend.dto.LoginResponse;
import com.medguardian.backend.dto.RegisterResponse;
import com.medguardian.backend.entity.AuthToken;
import com.medguardian.backend.entity.User;
import com.medguardian.backend.exception.DuplicateEmailException;
import com.medguardian.backend.exception.GlobalExceptionHandler;
import com.medguardian.backend.exception.InvalidCredentialsException;
import com.medguardian.backend.exception.InvalidTokenException;
import com.medguardian.backend.exception.PasswordMismatchException;
import com.medguardian.backend.service.AuthService;
import com.medguardian.backend.service.TokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.lang.reflect.Field;
import java.time.Duration;
import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {AuthController.class, UserController.class})
@Import({
		SecurityConfig.class,
		BearerTokenAuthenticationFilter.class,
		RestAuthenticationEntryPoint.class,
		RestAccessDeniedHandler.class,
		GlobalExceptionHandler.class
})
class AuthControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AuthService authService;

	@MockitoBean
	private TokenService tokenService;

	@Test
	void register_returns201OnSuccess() throws Exception {
		when(authService.register(any())).thenReturn(
				RegisterResponse.success(1L, "Balaji Kumar", "balaji@example.com")
		);

		mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "fullName": "Balaji Kumar",
								  "email": "balaji@example.com",
								  "password": "Password123",
								  "confirmPassword": "Password123"
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("SUCCESS"))
				.andExpect(jsonPath("$.id").value(1))
				.andExpect(jsonPath("$.fullName").value("Balaji Kumar"))
				.andExpect(jsonPath("$.email").value("balaji@example.com"))
				.andExpect(jsonPath("$.message").value("User registered successfully"));
	}

	@Test
	void register_returns400OnValidationErrors() throws Exception {
		mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "fullName": "",
								  "email": "not-an-email",
								  "password": "short",
								  "confirmPassword": ""
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value("FAILED"))
				.andExpect(jsonPath("$.errors.fullName").exists())
				.andExpect(jsonPath("$.errors.email").exists())
				.andExpect(jsonPath("$.errors.password").exists())
				.andExpect(jsonPath("$.errors.confirmPassword").exists());
	}

	@Test
	void register_returns400OnPasswordMismatch() throws Exception {
		when(authService.register(any())).thenThrow(
				new PasswordMismatchException("Password and confirmPassword do not match")
		);

		mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "fullName": "Balaji Kumar",
								  "email": "balaji@example.com",
								  "password": "Password123",
								  "confirmPassword": "OtherPassword123"
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value("FAILED"))
				.andExpect(jsonPath("$.message").value("Password and confirmPassword do not match"));
	}

	@Test
	void register_returns409OnDuplicateEmail() throws Exception {
		when(authService.register(any())).thenThrow(
				new DuplicateEmailException("An account with this email already exists")
		);

		mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "fullName": "Balaji Kumar",
								  "email": "balaji@example.com",
								  "password": "Password123",
								  "confirmPassword": "Password123"
								}
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value("FAILED"))
				.andExpect(jsonPath("$.message").value("An account with this email already exists"));
	}

	@Test
	void login_returns200WithTokenPayloadOnSuccess() throws Exception {
		Instant expiresAt = Instant.parse("2026-12-30T00:00:00Z");
		when(authService.login(any())).thenReturn(
				LoginResponse.success("tok_123", expiresAt, "Balaji Kumar", "balaji@example.com")
		);

		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "email": "balaji@example.com",
								  "password": "Password123"
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("SUCCESS"))
				.andExpect(jsonPath("$.message").value("Login successful"))
				.andExpect(jsonPath("$.token").value("tok_123"))
				.andExpect(jsonPath("$.expiresAt").value("2026-12-30T00:00:00Z"))
				.andExpect(jsonPath("$.fullName").value("Balaji Kumar"))
				.andExpect(jsonPath("$.email").value("balaji@example.com"));
	}

	@Test
	void login_returns401OnInvalidCredentials() throws Exception {
		when(authService.login(any())).thenThrow(new InvalidCredentialsException());

		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "email": "balaji@example.com",
								  "password": "WrongPassword"
								}
								"""))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.status").value("FAILED"))
				.andExpect(jsonPath("$.message").value("Invalid email or password"));
	}

	@Test
	void sessionAndUserMe_return200ForValidBearerToken() throws Exception {
		User user = new User("Balaji Kumar", "balaji@example.com", "hashed");
		setField(user, "id", 7L);
		Instant now = Instant.parse("2026-12-29T10:00:00Z");
		Instant expiresAt = now.plus(Duration.ofHours(14));
		AuthToken token = new AuthToken("valid-token", user, now, expiresAt);

		when(tokenService.extractBearerToken("Bearer valid-token")).thenReturn("valid-token");
		when(tokenService.validateToken("valid-token")).thenReturn(token);

		mockMvc.perform(get("/api/auth/session")
						.header(HttpHeaders.AUTHORIZATION, "Bearer valid-token"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("SUCCESS"))
				.andExpect(jsonPath("$.id").value(7))
				.andExpect(jsonPath("$.fullName").value("Balaji Kumar"))
				.andExpect(jsonPath("$.email").value("balaji@example.com"))
				.andExpect(jsonPath("$.expiresAt").value(expiresAt.toString()));

		mockMvc.perform(get("/api/user/me")
						.header(HttpHeaders.AUTHORIZATION, "Bearer valid-token"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("SUCCESS"))
				.andExpect(jsonPath("$.id").value(7));
	}

	@Test
	void session_returns401WhenTokenMissingOrExpired() throws Exception {
		mockMvc.perform(get("/api/auth/session"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.status").value("FAILED"));

		when(tokenService.extractBearerToken("Bearer expired-token")).thenReturn("expired-token");
		when(tokenService.validateToken("expired-token"))
				.thenThrow(new InvalidTokenException("Authentication token has expired"));

		mockMvc.perform(get("/api/auth/session")
						.header(HttpHeaders.AUTHORIZATION, "Bearer expired-token"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.status").value("FAILED"))
				.andExpect(jsonPath("$.message").value("Authentication token has expired"));
	}

	@Test
	void corsPreflight_allowsLocalReactOrigins() throws Exception {
		mockMvc.perform(options("/api/auth/login")
						.header(HttpHeaders.ORIGIN, "http://localhost:5173")
						.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"));

		mockMvc.perform(options("/api/auth/register")
						.header(HttpHeaders.ORIGIN, "http://localhost:3000")
						.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000"));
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
