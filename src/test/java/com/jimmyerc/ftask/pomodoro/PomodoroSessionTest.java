package com.jimmyerc.ftask.pomodoro;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.support.IntegrationTest;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class PomodoroSessionTest extends IntegrationTest {

	private String token;
	private String projectId;

	@BeforeEach
	void createProject() {
		token = accessTokenOf("jimmy@example.com");
		projectId = json(mvc.post().uri("/api/v1/projects").header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"FTask\"}").exchange(), "$.id");
	}

	@Test
	void theFirstSessionStartsTheTaskAndTheProject() {
		String taskId = createTask(2);

		assertThat(record(taskId, "COMPLETED")).hasStatus(HttpStatus.CREATED)
				.bodyJson().satisfies(body -> {
					assertThat(body).extractingPath("$.session.status").isEqualTo("COMPLETED");
					assertThat(body).extractingPath("$.session.durationSeconds").isEqualTo(1500);
					assertThat(body).extractingPath("$.task.status").isEqualTo("IN_PROGRESS");
					assertThat(body).extractingPath("$.task.completedPomodoros").isEqualTo(1);
				});
		assertThat(projectStatus()).isEqualTo("IN_PROGRESS");
	}

	@Test
	void anInterruptedSessionDoesNotAddAPomodoroButStartsTheTask() {
		String taskId = createTask(2);

		assertThat(record(taskId, "INTERRUPTED")).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.task.completedPomodoros").isEqualTo(0);
			assertThat(body).extractingPath("$.task.status").isEqualTo("IN_PROGRESS");
		});
	}

	@Test
	void pomodorosCanExceedTheEstimate() {
		String taskId = createTask(1);
		record(taskId, "COMPLETED");

		assertThat(record(taskId, "COMPLETED")).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.task.completedPomodoros").isEqualTo(2);
			assertThat(body).extractingPath("$.task.status").isEqualTo("IN_PROGRESS");
		});
	}

	@Test
	void autoCompleteFinishesTheTaskAtItsEstimate() {
		mvc.patch().uri("/api/v1/pomodoro/settings").header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content("{\"autoCompleteTasks\": true}").exchange();
		String taskId = createTask(2);

		assertThat(record(taskId, "COMPLETED")).bodyJson().extractingPath("$.task.status").isEqualTo("IN_PROGRESS");
		assertThat(record(taskId, "COMPLETED")).bodyJson().extractingPath("$.task.status").isEqualTo("COMPLETED");
	}

	@Test
	void aCompletedTaskAcceptsMoreSessionsAndStaysCompleted() {
		String taskId = createTask(1);
		mvc.post().uri("/api/v1/tasks/" + taskId + "/complete").header(authorization(), bearer(token)).exchange();

		assertThat(record(taskId, "COMPLETED")).hasStatus(HttpStatus.CREATED)
				.bodyJson().satisfies(body -> {
					assertThat(body).extractingPath("$.task.status").isEqualTo("COMPLETED");
					assertThat(body).extractingPath("$.task.completedPomodoros").isEqualTo(1);
				});
	}

	@Test
	void aSessionSentAgainCountsOnce() {
		String taskId = createTask(3);
		Instant end = Instant.now();
		Instant start = end.minus(Duration.ofMinutes(25));
		String sessionId = json(record(taskId, start, end, "COMPLETED"), "$.session.id");

		assertThat(record(taskId, start, end, "COMPLETED")).hasStatus(HttpStatus.CREATED)
				.bodyJson().satisfies(body -> {
					assertThat(body).extractingPath("$.session.id").isEqualTo(sessionId);
					assertThat(body).extractingPath("$.task.completedPomodoros").isEqualTo(1);
				});
		assertThat(jdbc.queryForObject("SELECT count(*) FROM pomodoro_sessions", Integer.class)).isEqualTo(1);
	}

	@Test
	void copiesOfASessionSentAtOnceCountOnce() {
		String taskId = createTask(3);
		Instant end = Instant.now();
		Instant start = end.minus(Duration.ofMinutes(25));

		try (ExecutorService senders = Executors.newFixedThreadPool(4)) {
			for (int i = 0; i < 4; i++) {
				senders.submit(() -> record(taskId, start, end, "COMPLETED"));
			}
		}

		assertThat(jdbc.queryForObject("SELECT count(*) FROM pomodoro_sessions", Integer.class)).isEqualTo(1);
		assertThat(jdbc.queryForObject("SELECT completed_pomodoros FROM tasks", Integer.class)).isEqualTo(1);
	}

	@Test
	void listsTheSessionsOfATaskNewestFirst() {
		String taskId = createTask(3);
		Instant now = Instant.now();
		record(taskId, now.minus(Duration.ofHours(2)), now.minus(Duration.ofMinutes(95)), "COMPLETED");
		record(taskId, now.minus(Duration.ofMinutes(30)), now.minus(Duration.ofMinutes(20)), "INTERRUPTED");

		assertThat(mvc.get().uri("/api/v1/tasks/" + taskId + "/sessions").header(authorization(), bearer(token)))
				.hasStatus(HttpStatus.OK)
				.bodyJson().extractingPath("$[*].status").asArray().containsExactly("INTERRUPTED", "COMPLETED");
	}

	@Test
	void validatesTheTimes() {
		String taskId = createTask(1);
		Instant now = Instant.now();

		assertThat(record(taskId, now, now.minusSeconds(60), "COMPLETED")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(record(taskId, now, now.plus(Duration.ofHours(1)), "COMPLETED")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(record(taskId, now.minusSeconds(60), now, "PAUSED")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(mvc.post().uri("/api/v1/tasks/" + taskId + "/sessions").header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content("{\"status\": \"COMPLETED\"}"))
				.hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void anotherUsersTaskIsNotFound() {
		String taskId = createTask(1);
		String otherToken = accessTokenOf("other@example.com");
		Instant now = Instant.now();

		assertThat(mvc.post().uri("/api/v1/tasks/" + taskId + "/sessions").header(authorization(), bearer(otherToken))
				.contentType(MediaType.APPLICATION_JSON).content(sessionJson(now.minusSeconds(1500), now, "COMPLETED")))
				.hasStatus(HttpStatus.NOT_FOUND);
	}

	@Test
	void sessionsSurviveTheDeletionOfTheirTask() {
		String taskId = createTask(1);
		record(taskId, "COMPLETED");

		mvc.delete().uri("/api/v1/tasks/" + taskId).header(authorization(), bearer(token)).exchange();

		assertThat(jdbc.queryForObject("SELECT count(*) FROM pomodoro_sessions", Integer.class)).isEqualTo(1);
	}

	private String createTask(int estimatedPomodoros) {
		return json(mvc.post().uri("/api/v1/projects/" + projectId + "/tasks").header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\": \"Tarea\", \"estimatedPomodoros\": " + estimatedPomodoros + "}")
				.exchange(), "$.id");
	}

	private MvcTestResult record(String taskId, String status) {
		Instant now = Instant.now();
		return record(taskId, now.minus(Duration.ofMinutes(25)), now, status);
	}

	private MvcTestResult record(String taskId, Instant startedAt, Instant endedAt, String status) {
		return mvc.post().uri("/api/v1/tasks/" + taskId + "/sessions").header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content(sessionJson(startedAt, endedAt, status)).exchange();
	}

	private static String sessionJson(Instant startedAt, Instant endedAt, String status) {
		return """
				{"startedAt": "%s", "endedAt": "%s", "status": "%s"}
				""".formatted(startedAt, endedAt, status);
	}

	private String projectStatus() {
		return json(mvc.get().uri("/api/v1/projects/" + projectId).header(authorization(), bearer(token)).exchange(),
				"$.status");
	}

}
