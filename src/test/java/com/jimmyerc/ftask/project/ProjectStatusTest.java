package com.jimmyerc.ftask.project;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class ProjectStatusTest extends IntegrationTest {

	private String token;
	private String projectId;

	@BeforeEach
	void createProject() {
		token = accessTokenOf("jimmy@example.com");
		projectId = json(mvc.post().uri("/api/v1/projects").header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content("""
						{"name": "FTask"}
						""").exchange(), "$.id");
	}

	@Test
	void completesTheProject() {
		assertThat(action(token, "complete")).hasStatus(HttpStatus.OK)
				.bodyJson().satisfies(body -> {
					assertThat(body).extractingPath("$.status").isEqualTo("COMPLETED");
					assertThat(body).hasPathSatisfying("$.completedAt", value -> assertThat(value).isNotNull());
				});
	}

	@Test
	void completingTwiceIsAConflict() {
		action(token, "complete");

		assertThat(action(token, "complete")).hasStatus(HttpStatus.CONFLICT);
	}

	@Test
	void reopensToPendingWithoutPomodoros() {
		action(token, "complete");

		assertThat(action(token, "reopen")).hasStatus(HttpStatus.OK)
				.bodyJson().satisfies(body -> {
					assertThat(body).extractingPath("$.status").isEqualTo("PENDING");
					assertThat(body).extractingPath("$.completedAt").isNull();
				});
	}

	@Test
	void reopeningAProjectNotCompletedIsAConflict() {
		assertThat(action(token, "reopen")).hasStatus(HttpStatus.CONFLICT);
	}

	@Test
	void anotherUserCannotChangeIt() {
		assertThat(action(accessTokenOf("other@example.com"), "complete")).hasStatus(HttpStatus.NOT_FOUND);
	}

	@Test
	void filterFindsCompletedProjects() {
		action(token, "complete");

		assertThat(mvc.get().uri("/api/v1/projects?status=COMPLETED").header(authorization(), bearer(token)))
				.bodyJson().extractingPath("$.length()").isEqualTo(1);
	}

	private MvcTestResult action(String accessToken, String action) {
		return mvc.post().uri("/api/v1/projects/" + projectId + "/" + action)
				.header(authorization(), bearer(accessToken)).exchange();
	}

}
