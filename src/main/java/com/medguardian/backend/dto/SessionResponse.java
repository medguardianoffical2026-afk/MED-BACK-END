package com.medguardian.backend.dto;

import com.medguardian.backend.config.AuthenticatedUser;

import java.time.Instant;

public record SessionResponse(
		String status,
		Long id,
		String fullName,
		String email,
		Instant expiresAt
) {
	public static SessionResponse from(AuthenticatedUser user) {
		return new SessionResponse("SUCCESS", user.id(), user.fullName(), user.email(), user.expiresAt());
	}
}
