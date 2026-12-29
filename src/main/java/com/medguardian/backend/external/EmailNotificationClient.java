package com.medguardian.backend.external;

/**
 * Integration boundary for outbound email / greeting providers (e.g., SendGrid, Resend, SES).
 */
public interface EmailNotificationClient {

	void sendWelcomeEmail(String recipientEmail, String fullName);

	void sendEmail(String recipientEmail, String subject, String body);
}
