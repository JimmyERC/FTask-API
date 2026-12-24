package com.jimmyerc.ftask.shared.infrastructure.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** With a list written as in {@code CORS_ALLOWED_ORIGINS}. */
@TestPropertySource(properties =
		"ftask.security.cors.allowed-origins=https://ftask.example.com, http://localhost:[*]")
class CorsTest extends IntegrationTest {

	private static final String PROJECTS = "/api/v1/projects";

	@ParameterizedTest
	@ValueSource(strings = {"https://ftask.example.com", "http://localhost:4200"})
	void preflightOfAnAllowedOriginNeedsNoToken(String origin) {
		MvcTestResult result = preflight(origin, "PATCH", "authorization,content-type");

		assertThat(result).hasStatus(HttpStatus.OK);
		assertThat(result).headers().hasValue(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, origin);
		assertThat(result.getResponse().getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS)).contains("PATCH");
		assertThat(result).headers().doesNotContainHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS);
	}

	@ParameterizedTest
	@ValueSource(strings = {"https://evil.example.com", "http://ftask.example.com",
			"https://ftask.example.com.evil.com", "null"})
	void otherOriginsAreRejected(String origin) {
		MvcTestResult result = preflight(origin, "GET", "authorization");

		assertThat(result).hasStatus(HttpStatus.FORBIDDEN);
		assertThat(result).headers().doesNotContainHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN);
	}

	@Test
	void errorsCanBeReadByTheBrowserToo() {
		MvcTestResult result = mvc.get().uri(PROJECTS)
				.header(HttpHeaders.ORIGIN, "https://ftask.example.com").exchange();

		assertThat(result).hasStatus(HttpStatus.UNAUTHORIZED);
		assertThat(result).headers().hasValue(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "https://ftask.example.com");
	}

	@Test
	void clientsWithoutOriginAreNotAffected() {
		assertThat(mvc.get().uri(PROJECTS)).hasStatus(HttpStatus.UNAUTHORIZED);
	}

	private MvcTestResult preflight(String origin, String method, String headers) {
		return mvc.options().uri(PROJECTS)
				.header(HttpHeaders.ORIGIN, origin)
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, method)
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, headers)
				.exchange();
	}

}
