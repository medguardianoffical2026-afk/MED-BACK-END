package com.medguardian.backend.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
		String status,
		String message,
		Instant timestamp,
		Map<String, String> errors
) {
	public static ErrorResponse of(String message) {
		return new ErrorResponse("FAILED", message, Instant.now(), null);
	}

	public static ErrorResponse validation(String message, Map<String, String> errors) {
		return new ErrorResponse("FAILED", message, Instant.now(), errors);
	}
}
