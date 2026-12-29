package com.medguardian.backend.external;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.external")
public record ExternalClientProperties(
		ProviderConfig sms,
		ProviderConfig email
) {
	public ExternalClientProperties {
		sms = sms == null ? ProviderConfig.defaults() : sms;
		email = email == null ? ProviderConfig.defaults() : email;
	}

	public record ProviderConfig(
			boolean enabled,
			String baseUrl,
			String apiKey,
			int connectTimeoutMs,
			int readTimeoutMs
	) {
		public ProviderConfig {
			baseUrl = baseUrl == null ? "" : baseUrl.trim();
			apiKey = apiKey == null ? "" : apiKey.trim();
			connectTimeoutMs = connectTimeoutMs <= 0 ? 3000 : connectTimeoutMs;
			readTimeoutMs = readTimeoutMs <= 0 ? 5000 : readTimeoutMs;
		}

		public static ProviderConfig defaults() {
			return new ProviderConfig(false, "", "", 3000, 5000);
		}
	}
}
