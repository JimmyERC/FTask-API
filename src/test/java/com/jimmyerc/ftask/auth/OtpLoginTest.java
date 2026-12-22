package com.jimmyerc.ftask.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class OtpLoginTest extends IntegrationTest {

	private static final String EMAIL = "jimmy@example.com";
	private static final String REQUEST = "/api/v1/auth/login/otp/request";
	private static final String VERIFY = "/api/v1/auth/login/otp/verify";

	@BeforeEach
	void verifiedUser() {
		registerVerified(EMAIL);
		emails.clear();
	}

	@Test
	void logsInWithTheEmailedCode() {
		assertThat(post(REQUEST, emailJson(EMAIL))).hasStatus(HttpStatus.ACCEPTED);

		assertThat(post(VERIFY, codeJson(EMAIL, emails.lastCodeSentTo(EMAIL))))
				.hasStatus(HttpStatus.OK)
				.bodyJson().extractingPath("$.tokenType").isEqualTo("Bearer");
	}

	@Test
	void theCodeWorksOnlyOnce() {
		post(REQUEST, emailJson(EMAIL));
		String code = emails.lastCodeSentTo(EMAIL);
		post(VERIFY, codeJson(EMAIL, code));

		assertThat(post(VERIFY, codeJson(EMAIL, code))).hasStatus(HttpStatus.UNAUTHORIZED);
	}

	@Test
	void unknownEmailsGetTheSameAnswerAndNoEmail() {
		assertThat(post(REQUEST, emailJson("nobody@example.com")))
				.hasStatus(HttpStatus.ACCEPTED)
				.bodyJson().extractingPath("$.message").isEqualTo("If the email can receive a code, it has been sent");

		assertThat(emails.sentTo("nobody@example.com")).isEmpty();
	}

	@Test
	void repeatedRequestsInsideTheCooldownSendOneEmail() {
		post(REQUEST, emailJson(EMAIL));
		post(REQUEST, emailJson(EMAIL));

		assertThat(emails.sentTo(EMAIL)).hasSize(1);
	}

	@Test
	void aWrongCodeIsUnauthorized() {
		post(REQUEST, emailJson(EMAIL));
		String wrong = emails.lastCodeSentTo(EMAIL).equals("000000") ? "111111" : "000000";

		assertThat(post(VERIFY, codeJson(EMAIL, wrong))).hasStatus(HttpStatus.UNAUTHORIZED);
	}

	private static String emailJson(String email) {
		return """
				{"email": "%s"}
				""".formatted(email);
	}

}
