package com.medguardian.backend.dto;

import java.time.Instant;

public record LoginResponse(
		String status,
		String message,
		String token,
		Instant expiresAt,
		String fullName,
		String email
) {
	public static LoginResponse success(String token, Instant expiresAt, String fullName, String email) {
		return new LoginResponse("SUCCESS", "Login successful", token, expiresAt, fullName, email);
	}
}
