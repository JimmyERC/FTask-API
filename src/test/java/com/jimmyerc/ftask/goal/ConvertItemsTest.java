package com.jimmyerc.ftask.goal;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Converting works the same for the items of the week and of a year. */
class ConvertItemsTest extends GoalApiTest {

	private static final String TASKS = """
			{"tasks": [{"name": "Ver la clase 1", "estimatedPomodoros": 2},
			           {"name": "Hacer la kata de la clase 1", "estimatedPomodoros": 3}]}
			""";

	private String section;

	@BeforeEach
	void createSection() {
		createYear(2027);
		section = section(2027, "Estudio");
	}

	@ParameterizedTest
	@ValueSource(strings = {"week", "goal"})
	void aProjectIsEstimatedFromItsTasks(String kind) {
		String path = newItem(kind, "Curso de Angular");

		MvcTestResult converted = send(path + "/convert-to-project", TASKS);

		assertThat(converted).hasStatus(HttpStatus.OK).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.projectId").isNotNull();
			assertThat(body).extractingPath("$.taskId").isNull();
			assertThat(body).extractingPath("$.done").isEqualTo(false);
		});
		String projectId = json(converted, "$.projectId");
		assertThat(get("/projects/" + projectId)).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.name").isEqualTo("Curso de Angular");
			assertThat(body).extractingPath("$.estimatedPomodoros").isEqualTo(5);
			assertThat(body).extractingPath("$.completedPomodoros").isEqualTo(0);
		});
		assertThat(get("/projects/" + projectId + "/tasks")).bodyJson().extractingPath("$[*].name").asArray()
				.containsExactly("Ver la clase 1", "Hacer la kata de la clase 1");
	}

	@ParameterizedTest
	@ValueSource(strings = {"week", "goal"})
	void theItemFollowsItsProject(String kind) {
		String path = newItem(kind, "Docly");
		String projectId = json(send(path + "/convert-to-project", TASKS), "$.projectId");

		send("/projects/" + projectId + "/complete", "");
		assertThat(patch(path, "{}")).bodyJson().extractingPath("$.done").isEqualTo(true);

		send("/projects/" + projectId + "/reopen", "");
		assertThat(patch(path, "{}")).bodyJson().extractingPath("$.done").isEqualTo(false);
		assertThat(patch(path, "{\"done\": true}")).hasStatus(HttpStatus.CONFLICT);
	}

	@ParameterizedTest
	@ValueSource(strings = {"week", "goal"})
	void theItemFollowsItsTaskUntilItIsDeleted(String kind) {
		String path = newItem(kind, "Estudiar POO");
		String projectId = json(send("/projects", "{\"name\": \"Universidad\"}"), "$.id");
		String taskId = json(send(path + "/convert-to-task",
				"{\"projectId\": \"" + projectId + "\", \"estimatedPomodoros\": 4}"), "$.taskId");
		assertThat(get("/tasks/" + taskId)).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.name").isEqualTo("Estudiar POO");
			assertThat(body).extractingPath("$.estimatedPomodoros").isEqualTo(4);
		});

		send("/tasks/" + taskId + "/complete", "");
		assertThat(patch(path, "{}")).bodyJson().extractingPath("$.done").isEqualTo(true);
		send("/tasks/" + taskId + "/reopen", "");
		delete("/projects/" + projectId);

		assertThat(patch(path, "{\"done\": true}")).hasStatus(HttpStatus.OK).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.taskId").isNull();
			assertThat(body).extractingPath("$.done").isEqualTo(true);
		});
	}

	@ParameterizedTest
	@ValueSource(strings = {"week", "goal"})
	void convertsOnlyOnceAndNotWhenDone(String kind) {
		String path = newItem(kind, "Docly");
		send(path + "/convert-to-project", TASKS);
		assertThat(send(path + "/convert-to-project", TASKS)).hasStatus(HttpStatus.CONFLICT);

		String done = newItem(kind, "Ver Dune");
		patch(done, "{\"done\": true}");
		assertThat(send(done + "/convert-to-project", TASKS)).hasStatus(HttpStatus.CONFLICT);
		assertThat(get("/projects")).bodyJson().extractingPath("$.length()").isEqualTo(1);
	}

	@ParameterizedTest
	@ValueSource(strings = {"week", "goal"})
	void theEstimateIsRequired(String kind) {
		String path = newItem(kind, "Docly");
		String projectId = json(send("/projects", "{\"name\": \"Universidad\"}"), "$.id");

		assertThat(send(path + "/convert-to-task", "{\"projectId\": \"" + projectId + "\"}"))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(send(path + "/convert-to-project", "{}")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(send(path + "/convert-to-project", "{\"tasks\": []}")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(send(path + "/convert-to-project", "{\"tasks\": [{\"name\": \"Clase 1\"}]}"))
				.hasStatus(HttpStatus.BAD_REQUEST);
	}

	@ParameterizedTest
	@ValueSource(strings = {"week", "goal"})
	void theProjectOfTheTaskIsOptional(String kind) {
		String path = newItem(kind, "Llamar al banco");

		String taskId = json(send(path + "/convert-to-task", "{\"estimatedPomodoros\": 1}"), "$.taskId");

		assertThat(get("/tasks/" + taskId)).bodyJson().extractingPath("$.projectId").isNull();
		send("/tasks/" + taskId + "/complete", "");
		assertThat(patch(path, "{}")).bodyJson().extractingPath("$.done").isEqualTo(true);
	}

	@Test
	void aLongTitleNeedsAProjectName() {
		String path = newItem("goal", "a".repeat(101));

		assertThat(send(path + "/convert-to-project", TASKS)).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(send(path + "/convert-to-project", TASKS.replace("{\"tasks\"", "{\"name\": \"Corto\", \"tasks\"")))
				.hasStatus(HttpStatus.OK);
	}

	@Test
	void foreignOrMissingProjectsAreNotFoundAndNothingIsConverted() {
		String path = newItem("week", "Estudiar");

		assertThat(send(path + "/convert-to-task",
				"{\"projectId\": \"" + UUID.randomUUID() + "\", \"estimatedPomodoros\": 1}"))
				.hasStatus(HttpStatus.NOT_FOUND);
		assertThat(patch(path, "{}")).bodyJson().extractingPath("$.taskId").isNull();
		token = accessTokenOf("other@example.com");
		assertThat(send(path + "/convert-to-project", TASKS)).hasStatus(HttpStatus.NOT_FOUND);
	}

	@Test
	void completingTheProjectCountsInTheYearProgress() {
		String projectId = json(send(newItem("goal", "Angular") + "/convert-to-project", TASKS), "$.projectId");
		send("/projects/" + projectId + "/complete", "");

		assertThat(get("/goal-lists")).bodyJson().extractingPath("$[0].done").isEqualTo(1);
		assertThat(get("/goal-lists/2027")).bodyJson().extractingPath("$.done").isEqualTo(1);
	}

	@Test
	void theWeekCleanupAndDeletingAnItemKeepTheProject() {
		String path = newItem("week", "Docly");
		String projectId = json(send(path + "/convert-to-project", TASKS), "$.projectId");
		send("/projects/" + projectId + "/complete", "");
		jdbc.update("UPDATE projects SET completed_at = completed_at - INTERVAL '30 days'");
		String other = newItem("week", "Otro");
		String otherProject = json(send(other + "/convert-to-project", TASKS), "$.projectId");

		assertThat(delete(other)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(get("/week/items")).bodyJson().extractingPath("$.items.length()").isEqualTo(0);

		assertThat(jdbc.queryForObject("SELECT count(*) FROM week_items", Integer.class)).isZero();
		assertThat(get("/projects/" + projectId)).hasStatus(HttpStatus.OK);
		assertThat(get("/projects/" + otherProject)).hasStatus(HttpStatus.OK);
	}

	@Test
	void theProjectListSumsItsTasks() {
		String projectId = json(send("/projects", "{\"name\": \"Vacío\"}"), "$.id");
		assertThat(get("/projects")).bodyJson().extractingPath("$[0].estimatedPomodoros").isEqualTo(0);

		String task = json(send("/projects/" + projectId + "/tasks",
				"{\"name\": \"A\", \"estimatedPomodoros\": 4}"), "$.id");
		send("/projects/" + projectId + "/tasks", "{\"name\": \"B\", \"estimatedPomodoros\": 2}");
		assertThat(get("/projects")).bodyJson().extractingPath("$[0].estimatedPomodoros").isEqualTo(6);

		delete("/tasks/" + task);
		assertThat(get("/projects")).bodyJson().extractingPath("$[0].estimatedPomodoros").isEqualTo(2);
	}

	/** @return the path of the new item */
	private String newItem(String kind, String title) {
		if (kind.equals("goal")) {
			return "/goal-items/" + item(section, title);
		}
		return "/week/items/" + json(send("/week/items", "{\"title\": \"" + title + "\"}"), "$.id");
	}

}
