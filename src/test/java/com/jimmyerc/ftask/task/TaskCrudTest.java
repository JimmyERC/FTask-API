package com.jimmyerc.ftask.task;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class TaskCrudTest extends IntegrationTest {

	private String token;
	private String projectId;

	@BeforeEach
	void createProject() {
		token = accessTokenOf("jimmy@example.com");
		projectId = createProject(token, "FTask");
	}

	@Test
	void createsAPendingTask() {
		MvcTestResult result = createTask(projectId, """
				{"name": "Diseñar la base de datos", "description": "Tablas y relaciones", "estimatedPomodoros": 4}
				""");

		assertThat(result).hasStatus(HttpStatus.CREATED)
				.bodyJson().satisfies(body -> {
					assertThat(body).extractingPath("$.projectId").isEqualTo(projectId);
					assertThat(body).extractingPath("$.status").isEqualTo("PENDING");
					assertThat(body).extractingPath("$.estimatedPomodoros").isEqualTo(4);
					assertThat(body).extractingPath("$.completedPomodoros").isEqualTo(0);
				});
		assertThat(result).hasHeader("Location", "/api/v1/tasks/" + json(result, "$.id"));
	}

	@Test
	void theEstimateDefaultsToOne() {
		assertThat(createTask(projectId, """
				{"name": "Tarea rápida"}
				""")).bodyJson().extractingPath("$.estimatedPomodoros").isEqualTo(1);
	}

	@Test
	void validatesTheFields() {
		assertThat(createTask(projectId, """
				{"name": " "}
				""")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(createTask(projectId, """
				{"name": "Tarea", "estimatedPomodoros": 0}
				""")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(createTask(projectId, """
				{"name": "Tarea", "estimatedPomodoros": 101}
				""")).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void cannotUseAnotherUsersProject() {
		String foreignProject = createProject(accessTokenOf("other@example.com"), "Ajeno");

		assertThat(createTask(foreignProject, """
				{"name": "Intruso"}
				""")).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(get("/api/v1/projects/" + foreignProject + "/tasks")).hasStatus(HttpStatus.NOT_FOUND);
	}

	@Test
	void listsTasksByProjectAndAcrossProjects() {
		String otherProject = createProject(token, "Otro");
		createTask(projectId, """
				{"name": "Uno"}
				""");
		createTask(projectId, """
				{"name": "Dos"}
				""");
		createTask(otherProject, """
				{"name": "Tres"}
				""");

		assertThat(get("/api/v1/projects/" + projectId + "/tasks"))
				.bodyJson().extractingPath("$[*].name").asArray().containsExactly("Uno", "Dos");
		assertThat(get("/api/v1/tasks")).bodyJson().extractingPath("$.length()").isEqualTo(3);
		assertThat(get("/api/v1/tasks?status=PENDING")).bodyJson().extractingPath("$.length()").isEqualTo(3);
		assertThat(get("/api/v1/tasks?status=COMPLETED")).bodyJson().extractingPath("$.length()").isEqualTo(0);
		assertThat(get("/api/v1/tasks?status=DONE")).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void anotherUsersTaskIsNotFound() {
		String foreignToken = accessTokenOf("other@example.com");
		String foreignProject = createProject(foreignToken, "Ajeno");
		String foreignTask = json(mvc.post().uri("/api/v1/projects/" + foreignProject + "/tasks")
				.header(authorization(), bearer(foreignToken)).contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\": \"Ajena\"}").exchange(), "$.id");

		assertThat(get("/api/v1/tasks/" + foreignTask)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(get("/api/v1/tasks")).bodyJson().extractingPath("$.length()").isEqualTo(0);
	}

	@Test
	void updatesOnlyTheFieldsSent() {
		String taskId = json(createTask(projectId, """
				{"name": "Tarea", "description": "Detalle", "estimatedPomodoros": 2}
				"""), "$.id");

		assertThat(patch(taskId, """
				{"estimatedPomodoros": 5}
				""")).hasStatus(HttpStatus.OK)
				.bodyJson().satisfies(body -> {
					assertThat(body).extractingPath("$.estimatedPomodoros").isEqualTo(5);
					assertThat(body).extractingPath("$.name").isEqualTo("Tarea");
					assertThat(body).extractingPath("$.description").isEqualTo("Detalle");
				});
		assertThat(patch(taskId, """
				{"description": ""}
				""")).bodyJson().extractingPath("$.description").isNull();
		assertThat(patch(taskId, """
				{"estimatedPomodoros": 0}
				""")).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void deletedTasksDisappear() {
		String taskId = json(createTask(projectId, """
				{"name": "Borrar"}
				"""), "$.id");

		assertThat(mvc.delete().uri("/api/v1/tasks/" + taskId).header(authorization(), bearer(token)))
				.hasStatus(HttpStatus.NO_CONTENT);

		assertThat(get("/api/v1/tasks/" + taskId)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(get("/api/v1/projects/" + projectId + "/tasks")).bodyJson().extractingPath("$.length()")
				.isEqualTo(0);
	}

	@Test
	void deletingTheProjectHidesItsTasks() {
		String taskId = json(createTask(projectId, """
				{"name": "Huérfana"}
				"""), "$.id");

		mvc.delete().uri("/api/v1/projects/" + projectId).header(authorization(), bearer(token)).exchange();

		assertThat(get("/api/v1/tasks/" + taskId)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(get("/api/v1/tasks")).bodyJson().extractingPath("$.length()").isEqualTo(0);
	}

	@Test
	void addingATaskReopensACompletedProject() {
		mvc.post().uri("/api/v1/projects/" + projectId + "/complete").header(authorization(), bearer(token))
				.exchange();

		createTask(projectId, """
				{"name": "Se me olvidó esto"}
				""");

		assertThat(get("/api/v1/projects/" + projectId)).bodyJson().extractingPath("$.status").isEqualTo("PENDING");
	}

	@Test
	void reopeningAProjectWithPomodorosGoesInProgress() {
		String taskId = json(createTask(projectId, """
				{"name": "Con pomodoros"}
				"""), "$.id");
		jdbc.update("UPDATE tasks SET completed_pomodoros = 2 WHERE id = ?::uuid", taskId);
		mvc.post().uri("/api/v1/projects/" + projectId + "/complete").header(authorization(), bearer(token))
				.exchange();

		assertThat(mvc.post().uri("/api/v1/projects/" + projectId + "/reopen").header(authorization(), bearer(token)))
				.bodyJson().extractingPath("$.status").isEqualTo("IN_PROGRESS");
	}

	private String createProject(String accessToken, String name) {
		return json(mvc.post().uri("/api/v1/projects").header(authorization(), bearer(accessToken))
				.contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"" + name + "\"}").exchange(), "$.id");
	}

	private MvcTestResult createTask(String project, String json) {
		return mvc.post().uri("/api/v1/projects/" + project + "/tasks").header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content(json).exchange();
	}

	private MvcTestResult get(String uri) {
		return mvc.get().uri(uri).header(authorization(), bearer(token)).exchange();
	}

	private MvcTestResult patch(String taskId, String json) {
		return mvc.patch().uri("/api/v1/tasks/" + taskId).header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content(json).exchange();
	}

}
