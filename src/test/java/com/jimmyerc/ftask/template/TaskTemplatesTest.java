package com.jimmyerc.ftask.template;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class TaskTemplatesTest extends IntegrationTest {

	private static final String MORNING = """
			{"name": "Rutina de estudio", "tasks": [
				{"name": "Repasar apuntes", "description": "Los de ayer", "estimatedPomodoros": 2},
				{"name": "Hacer ejercicios"}
			]}
			""";

	private String token;

	@BeforeEach
	void signIn() {
		token = accessTokenOf("jimmy@example.com");
	}

	@Test
	void savesTheTasksInOrder() {
		assertThat(send("/task-templates", MORNING)).hasStatus(HttpStatus.CREATED);

		assertThat(get("/task-templates")).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$[*].name").asArray().containsExactly("Rutina de estudio");
			assertThat(body).extractingPath("$[0].tasks[*].name").asArray()
					.containsExactly("Repasar apuntes", "Hacer ejercicios");
			assertThat(body).extractingPath("$[0].tasks[*].estimatedPomodoros").asArray().containsExactly(2, 1);
			assertThat(body).extractingPath("$[0].tasks[0].description").isEqualTo("Los de ayer");
		});
	}

	@Test
	void addsItsTasksToAProjectAfterTheExistingOnes() {
		String projectId = json(send("/projects", "{\"name\": \"Universidad\"}"), "$.id");
		send("/projects/" + projectId + "/tasks", "{\"name\": \"La primera\"}");
		send("/projects/" + projectId + "/complete", "");
		String template = template();

		assertThat(send(template + "/apply", "{\"projectId\": \"" + projectId + "\"}")).hasStatus(HttpStatus.CREATED)
				.bodyJson().extractingPath("$[*].projectId").asArray().containsExactly(projectId, projectId);

		assertThat(get("/projects/" + projectId + "/tasks")).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$[*].name").asArray()
					.containsExactly("La primera", "Repasar apuntes", "Hacer ejercicios");
			assertThat(body).extractingPath("$[*].position").asArray().containsExactly(0, 1, 2);
			assertThat(body).extractingPath("$[1].description").isEqualTo("Los de ayer");
		});
		assertThat(get("/projects/" + projectId)).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.status").isEqualTo("PENDING");
			assertThat(body).extractingPath("$.estimatedPomodoros").isEqualTo(4);
		});
	}

	@Test
	void canBeUsedWithoutAProjectAsManyTimesAsNeeded() {
		String template = template();

		assertThat(send(template + "/apply", "{}")).hasStatus(HttpStatus.CREATED);
		assertThat(send(template + "/apply", "")).hasStatus(HttpStatus.CREATED);

		assertThat(get("/tasks?withoutProject=true")).bodyJson().extractingPath("$[*].name").asArray()
				.containsExactly("Repasar apuntes", "Hacer ejercicios", "Repasar apuntes", "Hacer ejercicios");
	}

	@Test
	void changingOrDeletingItDoesNotTouchTheTasksItCreated() {
		String template = template();
		send(template + "/apply", "{}");

		assertThat(exchange(HttpMethod.PATCH, template, "{\"tasks\": [{\"name\": \"Otra\"}]}")).hasStatus(HttpStatus.OK)
				.bodyJson().satisfies(body -> {
					assertThat(body).extractingPath("$.name").isEqualTo("Rutina de estudio");
					assertThat(body).extractingPath("$.tasks[*].name").asArray().containsExactly("Otra");
				});
		exchange(HttpMethod.PATCH, template, "{\"name\": \"Tarde\"}");
		assertThat(get("/task-templates")).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$[0].name").isEqualTo("Tarde");
			assertThat(body).extractingPath("$[0].tasks[*].name").asArray().containsExactly("Otra");
		});

		assertThat(exchange(HttpMethod.DELETE, template, "")).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(get("/task-templates")).bodyJson().extractingPath("$.length()").isEqualTo(0);
		assertThat(get("/tasks")).bodyJson().extractingPath("$.length()").isEqualTo(2);
	}

	@Test
	void validatesTheFields() {
		assertThat(send("/task-templates", "{\"name\": \"Vacía\", \"tasks\": []}")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(send("/task-templates", "{\"name\": \" \", \"tasks\": [{\"name\": \"A\"}]}"))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(send("/task-templates", "{\"name\": \"A\", \"tasks\": [{\"name\": \"\"}]}"))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(send("/task-templates", "{\"name\": \"A\", \"tasks\": [{\"name\": \"A\", \"estimatedPomodoros\": 101}]}"))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(exchange(HttpMethod.PATCH, template(), "{\"tasks\": []}")).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void belongsOnlyToItsUser() {
		String mine = template();
		String myProject = json(send("/projects", "{\"name\": \"Mío\"}"), "$.id");
		token = accessTokenOf("other@example.com");

		assertThat(get("/task-templates")).bodyJson().extractingPath("$.length()").isEqualTo(0);
		assertThat(send(mine + "/apply", "{}")).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(exchange(HttpMethod.PATCH, mine, "{\"name\": \"X\"}")).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(exchange(HttpMethod.DELETE, mine, "")).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(send(template() + "/apply", "{\"projectId\": \"" + myProject + "\"}"))
				.hasStatus(HttpStatus.NOT_FOUND);
	}

	/** @return the path of a new template */
	private String template() {
		return "/task-templates/" + json(send("/task-templates", MORNING), "$.id");
	}

	private MvcTestResult send(String path, String json) {
		return exchange(HttpMethod.POST, path, json);
	}

	private MvcTestResult get(String path) {
		return exchange(HttpMethod.GET, path, "");
	}

	private MvcTestResult exchange(HttpMethod method, String path, String json) {
		return mvc.method(method).uri("/api/v1" + path).header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content(json).exchange();
	}

}
