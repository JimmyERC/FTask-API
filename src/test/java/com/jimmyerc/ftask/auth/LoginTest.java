package com.jimmyerc.ftask.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class LoginTest extends IntegrationTest {

	private static final String EMAIL = "jimmy@example.com";

	@Test
	void returnsTokensForValidCredentials() {
		registerVerified(EMAIL);

		assertThat(login("Jimmy@Example.com", PASSWORD))
				.hasStatus(HttpStatus.OK)
				.bodyJson()
				.satisfies(body -> {
					assertThat(body).extractingPath("$.tokenType").isEqualTo("Bearer");
					assertThat(body).extractingPath("$.expiresIn").isEqualTo(3600);
					assertThat(body).extractingPath("$.refreshExpiresIn").isEqualTo(2592000);
					assertThat(body).hasPathSatisfying("$.accessToken", token -> assertThat(token).isNotNull());
					assertThat(body).hasPathSatisfying("$.refreshToken", token -> assertThat(token).isNotNull());
				});
	}

	@Test
	void theAccessTokenOpensProtectedEndpoints() {
		String token = accessTokenOf(EMAIL);

		assertThat(mvc.get().uri("/api/v1/users/me").header(authorization(), bearer(token)))
				.hasStatus(HttpStatus.OK)
				.bodyJson().extractingPath("$.email").isEqualTo(EMAIL);
	}

	@Test
	void wrongPasswordAndUnknownEmailGiveTheSameAnswer() {
		registerVerified(EMAIL);

		assertThat(login(EMAIL, "WrongPass123")).hasStatus(HttpStatus.UNAUTHORIZED)
				.bodyJson().extractingPath("$.detail").isEqualTo("Invalid email or password");
		assertThat(login("nobody@example.com", PASSWORD)).hasStatus(HttpStatus.UNAUTHORIZED)
				.bodyJson().extractingPath("$.detail").isEqualTo("Invalid email or password");
	}

	@Test
	void anUnverifiedEmailIsForbidden() {
		register(EMAIL);

		assertThat(login(EMAIL, PASSWORD)).hasStatus(HttpStatus.FORBIDDEN);
	}

	@Test
	void protectedEndpointsNeedAValidToken() {
		assertThat(mvc.get().uri("/api/v1/users/me")).hasStatus(HttpStatus.UNAUTHORIZED);
		assertThat(mvc.get().uri("/api/v1/users/me").header(authorization(), bearer("not.a.jwt")))
				.hasStatus(HttpStatus.UNAUTHORIZED);
	}

}
