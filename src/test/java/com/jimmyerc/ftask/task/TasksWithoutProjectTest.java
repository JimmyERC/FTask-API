package com.jimmyerc.ftask.task;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class TasksWithoutProjectTest extends IntegrationTest {

	private String token;

	@BeforeEach
	void signIn() {
		token = accessTokenOf("jimmy@example.com");
	}

	@Test
	void createsATaskWithoutAProject() {
		MvcTestResult result = send("/tasks", "{\"name\": \"Llamar al banco\"}");

		assertThat(result).hasStatus(HttpStatus.CREATED).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.projectId").isNull();
			assertThat(body).extractingPath("$.status").isEqualTo("PENDING");
			assertThat(body).extractingPath("$.estimatedPomodoros").isEqualTo(1);
		});
		assertThat(result).hasHeader("Location", "/api/v1/tasks/" + json(result, "$.id"));
		assertThat(send("/tasks", "{\"name\": \" \"}")).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void listsThemApartAndTogetherWithTheRest() {
		String projectId = json(send("/projects", "{\"name\": \"FTask\"}"), "$.id");
		send("/projects/" + projectId + "/tasks", "{\"name\": \"Con proyecto\"}");
		String id = newTask();

		assertThat(get("/tasks?withoutProject=true")).bodyJson().extractingPath("$[*].id").asArray()
				.containsExactly(id);
		assertThat(get("/tasks?withoutProject=true&status=COMPLETED")).bodyJson().extractingPath("$.length()")
				.isEqualTo(0);
		assertThat(get("/tasks")).bodyJson().extractingPath("$.length()").isEqualTo(2);
		assertThat(get("/metrics/estimation")).bodyJson().extractingPath("$.pendingTasks").isEqualTo(2);
	}

	@Test
	void doPomodorosAndGetCompletedAndReopened() {
		String id = newTask();

		assertThat(send("/tasks/" + id + "/sessions", """
				{"startedAt": "2026-12-20T10:00:00Z", "endedAt": "2026-12-20T10:25:00Z", "status": "COMPLETED"}
				""")).hasStatus(HttpStatus.CREATED).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.task.status").isEqualTo("IN_PROGRESS");
			assertThat(body).extractingPath("$.task.completedPomodoros").isEqualTo(1);
		});
		assertThat(send("/tasks/" + id + "/complete", "")).bodyJson().extractingPath("$.status")
				.isEqualTo("COMPLETED");
		assertThat(send("/tasks/" + id + "/reopen", "")).hasStatus(HttpStatus.OK).bodyJson()
				.extractingPath("$.status").isEqualTo("IN_PROGRESS");
	}

	@Test
	void deletingAProjectKeepsThem() {
		String projectId = json(send("/projects", "{\"name\": \"FTask\"}"), "$.id");
		String id = newTask();

		mvc.delete().uri("/api/v1/projects/" + projectId).header(authorization(), bearer(token)).exchange();

		assertThat(get("/tasks/" + id)).hasStatus(HttpStatus.OK);
	}

	@Test
	void belongOnlyToTheirUser() {
		String id = newTask();
		token = accessTokenOf("other@example.com");

		assertThat(get("/tasks/" + id)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(get("/tasks?withoutProject=true")).bodyJson().extractingPath("$.length()").isEqualTo(0);
	}

	private String newTask() {
		return json(send("/tasks", "{\"name\": \"Suelta\"}"), "$.id");
	}

	private MvcTestResult send(String path, String json) {
		return mvc.post().uri("/api/v1" + path).header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content(json).exchange();
	}

	private MvcTestResult get(String path) {
		return mvc.get().uri("/api/v1" + path).header(authorization(), bearer(token)).exchange();
	}

}
