package com.medguardian.backend.controller;

import com.medguardian.backend.config.AuthenticatedUser;
import com.medguardian.backend.dto.LoginRequest;
import com.medguardian.backend.dto.LoginResponse;
import com.medguardian.backend.dto.RegisterRequest;
import com.medguardian.backend.dto.RegisterResponse;
import com.medguardian.backend.dto.SessionResponse;
import com.medguardian.backend.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthService authService;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/register")
	public ResponseEntity<RegisterResponse> register(@Valid @RequestBody RegisterRequest request) {
		RegisterResponse response = authService.register(request);
		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

	@PostMapping("/login")
	public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
		return ResponseEntity.ok(authService.login(request));
	}

	@GetMapping("/session")
	public ResponseEntity<SessionResponse> session(@AuthenticationPrincipal AuthenticatedUser authenticatedUser) {
		return ResponseEntity.ok(SessionResponse.from(authenticatedUser));
	}
}
