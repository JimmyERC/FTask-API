package com.jimmyerc.ftask.task;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.support.IntegrationTest;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class ClearCompletedTasksTest extends IntegrationTest {

	private String token;
	private String projectId;

	@BeforeEach
	void createProject() {
		token = accessTokenOf("jimmy@example.com");
		projectId = newProject();
	}

	@Test
	void takesOnlyTheCompletedTasksOfTheProjectOutOfTheLists() {
		String open = newTask(projectId);
		newCompletedTask(projectId);
		String otherProject = newCompletedTask(newProject());
		String loose = newCompletedTask(null);

		assertThat(send(tasksOf(projectId) + "/clear-completed")).hasStatus(HttpStatus.NO_CONTENT);

		assertIds(tasksOf(projectId), open);
		assertIds("/tasks", open, otherProject, loose);
		// A second time there is nothing to do.
		assertThat(send(tasksOf(projectId) + "/clear-completed")).hasStatus(HttpStatus.NO_CONTENT);
	}

	@Test
	void takesTheCompletedTasksWithoutAProjectOutOfTheLists() {
		String open = newTask(null);
		newCompletedTask(null);
		String inProject = newCompletedTask(projectId);

		assertThat(send("/tasks/clear-completed")).hasStatus(HttpStatus.NO_CONTENT);

		assertIds("/tasks?withoutProject=true", open);
		assertIds("/tasks", open, inProject);
	}

	@Test
	void theMetricsAndThePomodorosOfTheProjectStayTheSame() {
		String done = newTask(projectId);
		record(done);
		send("/tasks/" + done + "/complete");
		newTask(projectId);
		String metrics = body("/metrics?period=YEAR");
		String timeline = body("/metrics/timeline?period=YEAR");
		String estimation = json(get("/metrics/estimation"), "$.totalMinutes").toString();
		String project = body("/projects/" + projectId);
		String tasks = json(get("/tasks"), "$.length()").toString();
		assertThat(metrics).contains("\"completedTasks\":1");
		assertThat(project).contains("\"completedPomodoros\":1");

		send(tasksOf(projectId) + "/clear-completed");

		assertThat(body("/metrics?period=YEAR")).isEqualTo(metrics);
		assertThat(body("/metrics/timeline?period=YEAR")).isEqualTo(timeline);
		assertThat(json(get("/metrics/estimation"), "$.totalMinutes").toString()).isEqualTo(estimation);
		assertThat(body("/projects/" + projectId)).isEqualTo(project);
		assertThat(json(get("/tasks?includeCleared=true"), "$.length()").toString()).isEqualTo(tasks);
	}

	@Test
	void theLinkedItemsStayDone() {
		String item = json(send("/week/items", "{\"title\": \"Entregar\"}"), "$.id");
		String taskId = json(send("/week/items/" + item + "/convert-to-task", "{\"estimatedPomodoros\": 1}"),
				"$.taskId");
		send("/tasks/" + taskId + "/complete");

		send("/tasks/clear-completed");

		assertThat(body("/week/items")).contains("\"taskId\":\"" + taskId + "\"").contains("\"done\":true");
	}

	@Test
	void reopeningTheProjectDoesNotBringThemBackButReopeningOneDoes() {
		String id = newTask(projectId);
		send("/projects/" + projectId + "/complete");
		send(tasksOf(projectId) + "/clear-completed");

		send("/projects/" + projectId + "/reopen");
		assertIds(tasksOf(projectId));
		assertThat(get("/tasks/" + id)).bodyJson().extractingPath("$.status").isEqualTo("COMPLETED");

		assertThat(send("/tasks/" + id + "/reopen")).hasStatus(HttpStatus.OK);
		assertIds(tasksOf(projectId), id);
	}

	@Test
	void anotherUserCannotClearThem() {
		String done = newCompletedTask(projectId);
		String loose = newCompletedTask(null);
		String owner = token;
		token = accessTokenOf("other@example.com");

		assertThat(send(tasksOf(projectId) + "/clear-completed")).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(send("/tasks/clear-completed")).hasStatus(HttpStatus.NO_CONTENT);

		token = owner;
		assertIds("/tasks", done, loose);
	}

	private String newProject() {
		return json(send("/projects", "{\"name\": \"FTask\"}"), "$.id");
	}

	private String newTask(String project) {
		return json(send(project == null ? "/tasks" : tasksOf(project),
				"{\"name\": \"Tarea\", \"estimatedPomodoros\": 2}"), "$.id");
	}

	private String newCompletedTask(String project) {
		String id = newTask(project);
		send("/tasks/" + id + "/complete");
		return id;
	}

	private void record(String taskId) {
		Instant now = Instant.now();
		assertThat(send("/tasks/" + taskId + "/sessions", """
				{"startedAt": "%s", "endedAt": "%s", "status": "COMPLETED"}
				""".formatted(now.minus(Duration.ofMinutes(25)), now))).hasStatus(HttpStatus.CREATED);
	}

	private static String tasksOf(String project) {
		return "/projects/" + project + "/tasks";
	}

	private void assertIds(String uri, String... ids) {
		assertThat(get(uri)).hasStatus(HttpStatus.OK).bodyJson().extractingPath("$[*].id").asArray()
				.containsExactly((Object[]) ids);
	}

	private String body(String uri) {
		MvcTestResult result = get(uri);
		assertThat(result).hasStatus(HttpStatus.OK);
		return new String(result.getResponse().getContentAsByteArray());
	}

	private MvcTestResult get(String uri) {
		return mvc.get().uri("/api/v1" + uri).header(authorization(), bearer(token)).exchange();
	}

	private MvcTestResult send(String uri) {
		return send(uri, "");
	}

	private MvcTestResult send(String uri, String body) {
		return mvc.post().uri("/api/v1" + uri).header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content(body).exchange();
	}

}
