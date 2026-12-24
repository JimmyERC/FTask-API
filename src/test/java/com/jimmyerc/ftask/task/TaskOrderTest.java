package com.jimmyerc.ftask.task;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class TaskOrderTest extends IntegrationTest {

	private String token;
	private String project;

	@BeforeEach
	void createProject() {
		token = accessTokenOf("jimmy@example.com");
		project = "/projects/" + json(send("/projects", "{\"name\": \"Libro\"}"), "$.id") + "/tasks";
	}

	@Test
	void aNewTaskGoesLastAndCanBeMovedBeforeAnother() {
		task(project, "Sección 4");
		String third = task(project, "Sección 3");
		assertOrder(project, "Sección 4", "Sección 3");

		assertThat(patch(third, "{\"position\": 0}")).hasStatus(HttpStatus.OK).bodyJson()
				.extractingPath("$.position").isEqualTo(0);

		assertOrder(project, "Sección 3", "Sección 4");
		task(project, "Sección 5");
		assertOrder(project, "Sección 3", "Sección 4", "Sección 5");
	}

	@Test
	void aPositionPastTheEndMeansLast() {
		String a = task(project, "A");
		task(project, "B");
		task(project, "C");

		assertThat(patch(a, "{\"position\": 99}")).bodyJson().extractingPath("$.position").isEqualTo(2);

		assertOrder(project, "B", "C", "A");
		assertThat(patch(a, "{\"position\": -1}")).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void movingKeepsTheOtherFieldsAndTheCompletedTasks() {
		String a = task(project, "A");
		String b = task(project, "B");
		send("/tasks/" + a + "/complete", "");

		patch(b, "{\"position\": 0}");

		assertThat(get(project)).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$[*].name").asArray().containsExactly("B", "A");
			assertThat(body).extractingPath("$[*].status").asArray().containsExactly("PENDING", "COMPLETED");
		});
	}

	@Test
	void eachProjectAndTheTasksWithoutOneHaveTheirOwnOrder() {
		task(project, "A");
		task(project, "B");
		task("/tasks", "Suelta 1");
		String loose = task("/tasks", "Suelta 2");

		patch(loose, "{\"position\": 0}");

		assertOrder("/tasks?withoutProject=true", "Suelta 2", "Suelta 1");
		assertOrder(project, "A", "B");
	}

	private void assertOrder(String path, String... names) {
		assertThat(get(path)).bodyJson().extractingPath("$[*].name").asArray().containsExactly((Object[]) names);
	}

	private String task(String path, String name) {
		return json(send(path, "{\"name\": \"" + name + "\"}"), "$.id");
	}

	private MvcTestResult send(String path, String json) {
		return mvc.post().uri("/api/v1" + path).header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content(json).exchange();
	}

	private MvcTestResult patch(String taskId, String json) {
		return mvc.patch().uri("/api/v1/tasks/" + taskId).header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content(json).exchange();
	}

	private MvcTestResult get(String path) {
		return mvc.get().uri("/api/v1" + path).header(authorization(), bearer(token)).exchange();
	}

}
