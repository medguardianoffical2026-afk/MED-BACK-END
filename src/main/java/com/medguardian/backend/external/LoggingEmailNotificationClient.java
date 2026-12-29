package com.medguardian.backend.external;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default no-op email client active while app.external.email.enabled is false.
 */
@Component
@ConditionalOnProperty(name = "app.external.email.enabled", havingValue = "false", matchIfMissing = true)
public class LoggingEmailNotificationClient implements EmailNotificationClient {

	private static final Logger log = LoggerFactory.getLogger(LoggingEmailNotificationClient.class);

	@Override
	public void sendWelcomeEmail(String recipientEmail, String fullName) {
		log.debug("Email integration disabled; skipping welcome email for {}", recipientEmail);
	}

	@Override
	public void sendEmail(String recipientEmail, String subject, String body) {
		log.debug("Email integration disabled; skipping email '{}' for {}", subject, recipientEmail);
	}
}
