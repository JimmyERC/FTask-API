package com.jimmyerc.ftask.metrics;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.support.IntegrationTest;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class MetricsTest extends IntegrationTest {

	private String token;

	@BeforeEach
	void signIn() {
		token = accessTokenOf("jimmy@example.com");
	}

	@Test
	void anEmptyAccountHasZeroes() {
		assertThat(metrics("")).hasStatus(HttpStatus.OK).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.period").isEqualTo("TODAY");
			assertThat(body).extractingPath("$.timezone").isEqualTo("America/El_Salvador");
			assertThat(body).extractingPath("$.completedPomodoros").isEqualTo(0);
			assertThat(body).extractingPath("$.focusSeconds").isEqualTo(0);
			assertThat(body).extractingPath("$.completedTasks").isEqualTo(0);
			assertThat(body).extractingPath("$.completedProjects").isEqualTo(0);
			assertThat(body).extractingPath("$.inProgressProjects").isEqualTo(0);
		});
	}

	@Test
	void countsWhatHappenedInThePeriod() {
		String first = createProject("Uno");
		String second = createProject("Dos");
		String task = createTask(first);
		String other = createTask(second);
		Instant now = Instant.now();
		session(task, now.minus(Duration.ofMinutes(60)), now.minus(Duration.ofMinutes(35)), "COMPLETED");
		session(task, now.minus(Duration.ofMinutes(30)), now.minus(Duration.ofMinutes(20)), "INTERRUPTED");
		session(other, now.minus(Duration.ofMinutes(15)), now, "COMPLETED");
		post("/api/v1/tasks/" + task + "/complete");
		post("/api/v1/projects/" + second + "/complete");
		// Two years ago: outside every period.
		jdbc.update("""
				INSERT INTO pomodoro_sessions (id, user_id, task_id, started_at, ended_at, status, created_at)
				SELECT gen_random_uuid(), user_id, id, now() - interval '2 years 25 minutes', now() - interval '2 years',
					'COMPLETED', now() FROM tasks WHERE id = ?::uuid
				""", task);

		assertThat(metrics("?period=YEAR")).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.period").isEqualTo("YEAR");
			assertThat(body).extractingPath("$.completedPomodoros").isEqualTo(2);
			assertThat(body).extractingPath("$.focusSeconds").isEqualTo(50 * 60);
			assertThat(body).extractingPath("$.focusMinutes").isEqualTo(50);
			// The task completed by hand plus the one its project completed.
			assertThat(body).extractingPath("$.completedTasks").isEqualTo(2);
			assertThat(body).extractingPath("$.completedProjects").isEqualTo(1);
			assertThat(body).extractingPath("$.inProgressProjects").isEqualTo(1);
		});
	}

	@Test
	void aReopenedTaskNoLongerCounts() {
		String task = createTask(createProject("Uno"));
		post("/api/v1/tasks/" + task + "/complete");
		post("/api/v1/tasks/" + task + "/reopen");

		assertThat(metrics("?period=MONTH")).bodyJson().extractingPath("$.completedTasks").isEqualTo(0);
	}

	@Test
	void usesTheUsersTimezone() {
		mvc.patch().uri("/api/v1/users/me").header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content("{\"timezone\": \"Asia/Tokyo\"}").exchange();

		assertThat(metrics("?period=WEEK")).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.timezone").isEqualTo("Asia/Tokyo");
			assertThat(body).extractingPath("$.from").asString().endsWith("T00:00:00+09:00");
		});
	}

	@Test
	void onlyTheUsersOwnDataCounts() {
		String task = createTask(createProject("Uno"));
		post("/api/v1/tasks/" + task + "/complete");

		assertThat(mvc.get().uri("/api/v1/metrics?period=YEAR").header(authorization(),
				bearer(accessTokenOf("other@example.com"))))
				.bodyJson().extractingPath("$.completedTasks").isEqualTo(0);
	}

	@Test
	void rejectsAnUnknownPeriod() {
		assertThat(metrics("?period=DECADE")).hasStatus(HttpStatus.BAD_REQUEST);
	}

	private MvcTestResult metrics(String query) {
		return mvc.get().uri("/api/v1/metrics" + query).header(authorization(), bearer(token)).exchange();
	}

	private String createProject(String name) {
		return json(mvc.post().uri("/api/v1/projects").header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"" + name + "\"}").exchange(), "$.id");
	}

	private String createTask(String projectId) {
		return json(mvc.post().uri("/api/v1/projects/" + projectId + "/tasks").header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Tarea\", \"estimatedPomodoros\": 4}")
				.exchange(), "$.id");
	}

	private void session(String taskId, Instant startedAt, Instant endedAt, String status) {
		mvc.post().uri("/api/v1/tasks/" + taskId + "/sessions").header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"startedAt\": \"%s\", \"endedAt\": \"%s\", \"status\": \"%s\"}".formatted(startedAt, endedAt,
						status))
				.exchange();
	}

	private void post(String uri) {
		mvc.post().uri(uri).header(authorization(), bearer(token)).exchange();
	}

}
