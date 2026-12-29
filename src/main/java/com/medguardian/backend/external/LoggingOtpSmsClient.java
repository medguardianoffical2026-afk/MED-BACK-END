package com.medguardian.backend.external;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default no-op SMS/OTP client active while app.external.sms.enabled is false.
 */
@Component
@ConditionalOnProperty(name = "app.external.sms.enabled", havingValue = "false", matchIfMissing = true)
public class LoggingOtpSmsClient implements OtpSmsClient {

	private static final Logger log = LoggerFactory.getLogger(LoggingOtpSmsClient.class);

	@Override
	public void sendOtp(String phoneNumber, String otpCode) {
		log.debug("SMS/OTP integration disabled; skipping OTP dispatch to {}", phoneNumber);
	}
}
