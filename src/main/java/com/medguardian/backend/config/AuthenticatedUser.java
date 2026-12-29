package com.medguardian.backend.config;

import java.time.Instant;

/**
 * Principal placed in the SecurityContext after validating a Bearer token.
 */
public record AuthenticatedUser(
		Long id,
		String fullName,
		String email,
		Instant expiresAt
) {
}
