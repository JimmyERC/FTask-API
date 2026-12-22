package com.jimmyerc.ftask.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class SessionTest extends IntegrationTest {

	private static final String EMAIL = "jimmy@example.com";
	private static final String REFRESH = "/api/v1/auth/refresh";

	@Test
	void refreshRotatesTheToken() {
		String first = json(signedIn(EMAIL), "$.refreshToken");

		MvcTestResult refreshed = post(REFRESH, refreshJson(first));

		assertThat(refreshed).hasStatus(HttpStatus.OK);
		assertThat(json(refreshed, "$.refreshToken").toString()).isNotEqualTo(first);
	}

	@Test
	void reusingAnOldTokenClosesEverySession() {
		String first = json(signedIn(EMAIL), "$.refreshToken");
		String second = json(post(REFRESH, refreshJson(first)), "$.refreshToken");

		assertThat(post(REFRESH, refreshJson(first))).hasStatus(HttpStatus.UNAUTHORIZED);
		assertThat(post(REFRESH, refreshJson(second))).hasStatus(HttpStatus.UNAUTHORIZED);
	}

	@Test
	void anExpiredTokenIsRejected() {
		String token = json(signedIn(EMAIL), "$.refreshToken");
		jdbc.update("UPDATE refresh_tokens SET expires_at = now() - interval '1 second'");

		assertThat(post(REFRESH, refreshJson(token))).hasStatus(HttpStatus.UNAUTHORIZED);
	}

	@Test
	void logoutRevokesTheToken() {
		String token = json(signedIn(EMAIL), "$.refreshToken");

		assertThat(post("/api/v1/auth/logout", refreshJson(token))).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(post(REFRESH, refreshJson(token))).hasStatus(HttpStatus.UNAUTHORIZED);
	}

	@Test
	void anUnknownTokenIsRejected() {
		assertThat(post(REFRESH, refreshJson("made-up"))).hasStatus(HttpStatus.UNAUTHORIZED);
	}

}
