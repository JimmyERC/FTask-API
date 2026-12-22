package com.jimmyerc.ftask.task;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class TaskStatusTest extends IntegrationTest {

	private String token;
	private String projectId;

	@BeforeEach
	void createProject() {
		token = accessTokenOf("jimmy@example.com");
		projectId = json(mvc.post().uri("/api/v1/projects").header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"FTask\"}").exchange(), "$.id");
	}

	@Test
	void completesATaskAtAnyTime() {
		String taskId = createTask("Tarea");

		assertThat(post("/api/v1/tasks/" + taskId + "/complete")).hasStatus(HttpStatus.OK)
				.bodyJson().satisfies(body -> {
					assertThat(body).extractingPath("$.status").isEqualTo("COMPLETED");
					assertThat(body).hasPathSatisfying("$.completedAt", value -> assertThat(value).isNotNull());
				});
		assertThat(post("/api/v1/tasks/" + taskId + "/complete")).hasStatus(HttpStatus.CONFLICT);
	}

	@Test
	void reopensToPendingWithoutPomodoros() {
		String taskId = createTask("Tarea");
		post("/api/v1/tasks/" + taskId + "/complete");

		assertThat(post("/api/v1/tasks/" + taskId + "/reopen"))
				.bodyJson().extractingPath("$.status").isEqualTo("PENDING");
		assertThat(post("/api/v1/tasks/" + taskId + "/reopen")).hasStatus(HttpStatus.CONFLICT);
	}

	@Test
	void reopeningWithPomodorosGoesInProgressAndMovesTheProject() {
		String taskId = createTask("Tarea");
		post("/api/v1/tasks/" + taskId + "/complete");
		setPomodoros(taskId, 2);

		assertThat(post("/api/v1/tasks/" + taskId + "/reopen"))
				.bodyJson().extractingPath("$.status").isEqualTo("IN_PROGRESS");
		assertThat(projectStatus()).isEqualTo("IN_PROGRESS");
	}

	@Test
	void completingTheProjectCompletesEveryTaskKeepingItsPomodoros() {
		String first = createTask("Uno");
		String second = createTask("Dos");
		setPomodoros(second, 3);

		post("/api/v1/projects/" + projectId + "/complete");

		assertThat(task(first)).bodyJson().extractingPath("$.status").isEqualTo("COMPLETED");
		assertThat(task(second)).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.status").isEqualTo("COMPLETED");
			assertThat(body).extractingPath("$.completedPomodoros").isEqualTo(3);
		});
	}

	@Test
	void reopeningTheProjectPutsTheTasksBackAsTheyWere() {
		String done = createTask("Ya terminada");
		String pending = createTask("Pendiente");
		String inProgress = createTask("En curso");
		post("/api/v1/tasks/" + done + "/complete");
		jdbc.update("UPDATE tasks SET status = 'IN_PROGRESS', completed_pomodoros = 1 WHERE id = ?::uuid",
				inProgress);

		post("/api/v1/projects/" + projectId + "/complete");
		assertThat(post("/api/v1/projects/" + projectId + "/reopen"))
				.bodyJson().extractingPath("$.status").isEqualTo("IN_PROGRESS");

		assertThat(status(done)).isEqualTo("COMPLETED");
		assertThat(status(pending)).isEqualTo("PENDING");
		assertThat(status(inProgress)).isEqualTo("IN_PROGRESS");
	}

	@Test
	void reopeningOneTaskOfACompletedProjectReopensTheProject() {
		String first = createTask("Uno");
		String second = createTask("Dos");
		post("/api/v1/projects/" + projectId + "/complete");

		post("/api/v1/tasks/" + first + "/reopen");

		assertThat(projectStatus()).isEqualTo("PENDING");
		assertThat(status(first)).isEqualTo("PENDING");
		assertThat(status(second)).isEqualTo("PENDING");
	}

	@Test
	void anotherUserCannotChangeIt() {
		String taskId = createTask("Tarea");

		assertThat(mvc.post().uri("/api/v1/tasks/" + taskId + "/complete")
				.header(authorization(), bearer(accessTokenOf("other@example.com"))))
				.hasStatus(HttpStatus.NOT_FOUND);
	}

	private String createTask(String name) {
		return json(mvc.post().uri("/api/v1/projects/" + projectId + "/tasks").header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"" + name + "\"}").exchange(), "$.id");
	}

	private void setPomodoros(String taskId, int pomodoros) {
		jdbc.update("UPDATE tasks SET completed_pomodoros = ? WHERE id = ?::uuid", pomodoros, taskId);
	}

	private MvcTestResult post(String uri) {
		return mvc.post().uri(uri).header(authorization(), bearer(token)).exchange();
	}

	private MvcTestResult task(String taskId) {
		return mvc.get().uri("/api/v1/tasks/" + taskId).header(authorization(), bearer(token)).exchange();
	}

	private String status(String taskId) {
		return json(task(taskId), "$.status");
	}

	private String projectStatus() {
		return json(mvc.get().uri("/api/v1/projects/" + projectId).header(authorization(), bearer(token)).exchange(),
				"$.status");
	}

}
