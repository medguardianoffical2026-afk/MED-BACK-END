package com.medguardian.backend.config;

import com.medguardian.backend.external.ExternalClientProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class RestClientConfig {

	@Bean("smsRestClient")
	@ConditionalOnProperty(name = "app.external.sms.enabled", havingValue = "true")
	public RestClient smsRestClient(ExternalClientProperties properties) {
		return buildRestClient(properties.sms(), "app.external.sms.base-url");
	}

	@Bean("emailRestClient")
	@ConditionalOnProperty(name = "app.external.email.enabled", havingValue = "true")
	public RestClient emailRestClient(ExternalClientProperties properties) {
		return buildRestClient(properties.email(), "app.external.email.base-url");
	}

	private RestClient buildRestClient(ExternalClientProperties.ProviderConfig config, String propertyName) {
		if (config.baseUrl().isBlank()) {
			throw new IllegalStateException("Property " + propertyName + " must be configured when integration is enabled");
		}
		HttpClient httpClient = HttpClient.newBuilder()
				.connectTimeout(Duration.ofMillis(config.connectTimeoutMs()))
				.build();
		JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
		requestFactory.setReadTimeout(Duration.ofMillis(config.readTimeoutMs()));

		RestClient.Builder builder = RestClient.builder()
				.baseUrl(config.baseUrl())
				.requestFactory(requestFactory);

		if (!config.apiKey().isBlank()) {
			builder.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + config.apiKey());
		}

		return builder.build();
	}
}
