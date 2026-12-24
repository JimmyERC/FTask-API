package com.jimmyerc.ftask.goal;

import com.jimmyerc.ftask.support.IntegrationTest;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Requests shared by the goal tests, which happen on 24 December 2026. */
abstract class GoalApiTest extends IntegrationTest {

	private static final Instant TODAY = Instant.parse("2026-12-24T12:00:00Z");

	protected String token;

	@BeforeEach
	void signIn() {
		token = accessTokenOf("jimmy@example.com");
	}

	/** Tokens are checked against the real time, so they are issued with it. */
	@Override
	protected String accessTokenOf(String email) {
		clock.reset();
		String accessToken = super.accessTokenOf(email);
		clock.stopAt(TODAY);
		return accessToken;
	}

	protected String section(int year, String name) {
		return json(send("/goal-lists/" + year + "/sections", "{\"name\": \"" + name + "\"}"), "$.id");
	}

	protected String subsection(int year, String parentId, String name) {
		return json(send("/goal-lists/" + year + "/sections",
				"{\"name\": \"" + name + "\", \"parentId\": \"" + parentId + "\"}"), "$.id");
	}

	protected String item(String sectionId, String title) {
		return json(send("/goal-sections/" + sectionId + "/items", "{\"title\": \"" + title + "\"}"), "$.id");
	}

	protected MvcTestResult createYear(int year) {
		return send("/goal-lists", "{\"year\": " + year + "}");
	}

	protected MvcTestResult send(String path, String body) {
		return mvc.post().uri("/api/v1" + path).header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content(body).exchange();
	}

	protected MvcTestResult patch(String path, String body) {
		return mvc.patch().uri("/api/v1" + path).header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content(body).exchange();
	}

	protected MvcTestResult get(String path) {
		return mvc.get().uri("/api/v1" + path).header(authorization(), bearer(token)).exchange();
	}

	protected MvcTestResult delete(String path) {
		return mvc.delete().uri("/api/v1" + path).header(authorization(), bearer(token)).exchange();
	}

}
