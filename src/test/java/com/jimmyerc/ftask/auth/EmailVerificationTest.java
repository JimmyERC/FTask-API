package com.jimmyerc.ftask.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class EmailVerificationTest extends IntegrationTest {

	private static final String EMAIL = "jimmy@example.com";

	@BeforeEach
	void registerUser() {
		register(EMAIL);
	}

	@Test
	void verifiesTheEmailWithTheCode() {
		assertThat(post("/api/v1/auth/verify-email", codeJson(EMAIL, emails.lastCodeSentTo(EMAIL))))
				.hasStatus(HttpStatus.NO_CONTENT);

		assertThat(jdbc.queryForObject("SELECT email_verified FROM users", Boolean.class)).isTrue();
	}

	@Test
	void rejectsAWrongCode() {
		assertThat(post("/api/v1/auth/verify-email", codeJson(EMAIL, otherThan(emails.lastCodeSentTo(EMAIL)))))
				.hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void aCodeWorksOnlyOnce() {
		String code = emails.lastCodeSentTo(EMAIL);
		post("/api/v1/auth/verify-email", codeJson(EMAIL, code));

		assertThat(post("/api/v1/auth/verify-email", codeJson(EMAIL, code))).hasStatus(HttpStatus.CONFLICT);
	}

	@Test
	void rejectsAnExpiredCode() {
		jdbc.update("UPDATE otp_codes SET expires_at = now() - interval '1 second'");

		assertThat(post("/api/v1/auth/verify-email", codeJson(EMAIL, emails.lastCodeSentTo(EMAIL))))
				.hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void theCodeDiesAfterFiveWrongAttempts() {
		String code = emails.lastCodeSentTo(EMAIL);
		for (int i = 0; i < 5; i++) {
			post("/api/v1/auth/verify-email", codeJson(EMAIL, otherThan(code)));
		}

		assertThat(post("/api/v1/auth/verify-email", codeJson(EMAIL, code))).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void resendIsLimitedByTheCooldown() {
		assertThat(post("/api/v1/auth/verify-email/resend", emailJson(EMAIL)))
				.hasStatus(HttpStatus.TOO_MANY_REQUESTS);
	}

	@Test
	void resendInvalidatesThePreviousCode() {
		String oldCode = emails.lastCodeSentTo(EMAIL);
		jdbc.update("UPDATE otp_codes SET created_at = created_at - interval '2 minutes'");

		assertThat(post("/api/v1/auth/verify-email/resend", emailJson(EMAIL))).hasStatus(HttpStatus.ACCEPTED);
		String newCode = emails.lastCodeSentTo(EMAIL);

		if (!newCode.equals(oldCode)) {
			assertThat(post("/api/v1/auth/verify-email", codeJson(EMAIL, oldCode)))
					.hasStatus(HttpStatus.BAD_REQUEST);
		}
		assertThat(post("/api/v1/auth/verify-email", codeJson(EMAIL, newCode))).hasStatus(HttpStatus.NO_CONTENT);
	}

	@Test
	void resendForAnUnknownEmailSendsNothing() {
		assertThat(post("/api/v1/auth/verify-email/resend", emailJson("nobody@example.com")))
				.hasStatus(HttpStatus.ACCEPTED);

		assertThat(emails.sentTo("nobody@example.com")).isEmpty();
	}

	private static String emailJson(String email) {
		return """
				{"email": "%s"}
				""".formatted(email);
	}

	private static String otherThan(String code) {
		return code.equals("000000") ? "111111" : "000000";
	}

}
