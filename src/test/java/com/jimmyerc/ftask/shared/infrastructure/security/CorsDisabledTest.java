package com.jimmyerc.ftask.shared.infrastructure.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** As in prod without {@code CORS_ALLOWED_ORIGINS}. */
@TestPropertySource(properties = "ftask.security.cors.allowed-origins=")
class CorsDisabledTest extends IntegrationTest {

	@Test
	void requestsForwardedByAProxyStillWork() {
		MvcTestResult result = mvc.post().uri("/api/v1/auth/login")
				.header(HttpHeaders.ORIGIN, "http://localhost:4200")
				.contentType(MediaType.APPLICATION_JSON).content("{}").exchange();

		assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(result).headers().doesNotContainHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN);
	}

}
