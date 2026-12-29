package com.medguardian.backend.external;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

/**
 * RestClient-based email/greeting integration activated when app.external.email.enabled=true.
 * Adapt the endpoint path and payload schema to match your chosen email provider.
 */
@Component
@ConditionalOnProperty(name = "app.external.email.enabled", havingValue = "true")
public class RestEmailNotificationClient implements EmailNotificationClient {

	private static final Logger log = LoggerFactory.getLogger(RestEmailNotificationClient.class);

	private final RestClient restClient;

	public RestEmailNotificationClient(@Qualifier("emailRestClient") RestClient restClient) {
		this.restClient = restClient;
	}

	@Override
	public void sendWelcomeEmail(String recipientEmail, String fullName) {
		String subject = "Welcome to MedGuardian";
		String body = "Hello " + fullName + ", welcome to MedGuardian!";
		sendEmail(recipientEmail, subject, body);
	}

	@Override
	public void sendEmail(String recipientEmail, String subject, String body) {
		restClient.post()
				.uri("/emails/send")
				.contentType(MediaType.APPLICATION_JSON)
				.body(Map.of(
						"to", recipientEmail,
						"subject", subject,
						"body", body
				))
				.retrieve()
				.toBodilessEntity();
		log.info("Dispatched email request '{}' to external email provider", subject);
	}
}
