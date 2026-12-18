package com.jimmyerc.ftask.user;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class ChangePasswordTest extends IntegrationTest {

	private static final String EMAIL = "jimmy@example.com";
	private static final String NEW_PASSWORD = "NuevaClave456";

	@Test
	void changesThePasswordAndClosesTheSessions() {
		MvcTestResult session = signedIn(EMAIL);
		String accessToken = json(session, "$.accessToken");
		String refreshToken = json(session, "$.refreshToken");

		assertThat(change(accessToken, PASSWORD, NEW_PASSWORD)).hasStatus(HttpStatus.NO_CONTENT);

		assertThat(post("/api/v1/auth/refresh", refreshJson(refreshToken))).hasStatus(HttpStatus.UNAUTHORIZED);
		assertThat(login(EMAIL, PASSWORD)).hasStatus(HttpStatus.UNAUTHORIZED);
		assertThat(login(EMAIL, NEW_PASSWORD)).hasStatus(HttpStatus.OK);
	}

	@Test
	void requiresTheCurrentPassword() {
		String accessToken = accessTokenOf(EMAIL);

		assertThat(change(accessToken, "WrongPass123", NEW_PASSWORD)).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void appliesTheRegistrationRules() {
		String accessToken = accessTokenOf(EMAIL);

		assertThat(change(accessToken, PASSWORD, "short")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(change(accessToken, PASSWORD, PASSWORD)).hasStatus(HttpStatus.BAD_REQUEST);
	}

	private MvcTestResult change(String accessToken, String current, String next) {
		return mvc.put().uri("/api/v1/users/me/password").header(authorization(), bearer(accessToken))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"currentPassword": "%s", "newPassword": "%s"}
						""".formatted(current, next))
				.exchange();
	}

}
