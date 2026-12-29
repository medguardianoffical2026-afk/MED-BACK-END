package com.medguardian.backend.external;

/**
 * Integration boundary for outbound OTP / SMS providers (e.g., Twilio, MSG91, SNS).
 */
public interface OtpSmsClient {

	void sendOtp(String phoneNumber, String otpCode);
}
