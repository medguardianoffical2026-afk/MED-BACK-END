package com.medguardian.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.auth")
public record AuthProperties(long tokenTtlHours) {

	public AuthProperties {
		if (tokenTtlHours <= 0) {
			tokenTtlHours = 14;
		}
	}
}
