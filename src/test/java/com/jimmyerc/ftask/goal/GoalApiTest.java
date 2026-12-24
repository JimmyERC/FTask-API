package com.jimmyerc.ftask.goal;

import com.jimmyerc.ftask.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Requests shared by the goal tests. */
abstract class GoalApiTest extends IntegrationTest {

	protected String token;

	@BeforeEach
	void signIn() {
		token = accessTokenOf("jimmy@example.com");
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
