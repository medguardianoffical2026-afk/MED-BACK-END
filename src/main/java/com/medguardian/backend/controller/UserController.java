package com.medguardian.backend.controller;

import com.medguardian.backend.config.AuthenticatedUser;
import com.medguardian.backend.dto.SessionResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user")
public class UserController {

	@GetMapping("/me")
	public ResponseEntity<SessionResponse> me(@AuthenticationPrincipal AuthenticatedUser authenticatedUser) {
		return ResponseEntity.ok(SessionResponse.from(authenticatedUser));
	}
}
