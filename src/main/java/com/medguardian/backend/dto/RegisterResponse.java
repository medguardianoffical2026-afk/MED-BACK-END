package com.medguardian.backend.dto;

public record RegisterResponse(
		String status,
		String message,
		Long id,
		String fullName,
		String email
) {
	public static RegisterResponse success(Long id, String fullName, String email) {
		return new RegisterResponse("SUCCESS", "User registered successfully", id, fullName, email);
	}
}
