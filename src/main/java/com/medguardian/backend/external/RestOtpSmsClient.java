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
 * RestClient-based SMS/OTP integration activated when app.external.sms.enabled=true.
 * Adapt the endpoint path and payload schema to match your chosen SMS provider.
 */
@Component
@ConditionalOnProperty(name = "app.external.sms.enabled", havingValue = "true")
public class RestOtpSmsClient implements OtpSmsClient {

	private static final Logger log = LoggerFactory.getLogger(RestOtpSmsClient.class);

	private final RestClient restClient;

	public RestOtpSmsClient(@Qualifier("smsRestClient") RestClient restClient) {
		this.restClient = restClient;
	}

	@Override
	public void sendOtp(String phoneNumber, String otpCode) {
		restClient.post()
				.uri("/otp/send")
				.contentType(MediaType.APPLICATION_JSON)
				.body(Map.of(
						"to", phoneNumber,
						"otp", otpCode
				))
				.retrieve()
				.toBodilessEntity();
		log.info("Dispatched OTP request to external SMS provider");
	}
}
