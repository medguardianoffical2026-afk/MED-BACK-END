package com.medguardian.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app.cors")
public record CorsProperties(List<String> allowedOrigins) {

	public CorsProperties {
		if (allowedOrigins == null || allowedOrigins.isEmpty()) {
			allowedOrigins = List.of(
					"https://medguardianofficial.com",
					"https://www.medguardianofficial.com",
					"http://localhost:3000",
					"http://localhost:5173"
			);
		} else {
			allowedOrigins = allowedOrigins.stream()
					.map(String::trim)
					.filter(origin -> !origin.isEmpty() && !"*".equals(origin))
					.toList();
		}
	}
}
