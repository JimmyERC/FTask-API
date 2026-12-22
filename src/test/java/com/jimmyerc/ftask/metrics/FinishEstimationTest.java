package com.jimmyerc.ftask.metrics;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.support.IntegrationTest;
import java.time.Duration;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class FinishEstimationTest extends IntegrationTest {

	private String token;

	@BeforeEach
	void signIn() {
		token = accessTokenOf("jimmy@example.com");
	}

	@Test
	void withoutPendingWorkItFinishesNow() {
		assertThat(estimation("")).hasStatus(HttpStatus.OK).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.pendingTasks").isEqualTo(0);
			assertThat(body).extractingPath("$.remainingPomodoros").isEqualTo(0);
			assertThat(body).extractingPath("$.totalMinutes").isEqualTo(0);
			assertThat(body).extractingPath("$.timezone").isEqualTo("America/El_Salvador");
		});
	}

	@Test
	void addsUpTheRemainingPomodorosOfUnfinishedTasks() {
		String project = createProject("Uno");
		String partly = createTask(project, 3);
		createTask(project, 2);
		String done = createTask(project, 4);
		String over = createTask(project, 1);
		jdbc.update("UPDATE tasks SET completed_pomodoros = 1, status = 'IN_PROGRESS' WHERE id = ?::uuid", partly);
		jdbc.update("UPDATE tasks SET completed_pomodoros = 3, status = 'IN_PROGRESS' WHERE id = ?::uuid", over);
		post("/api/v1/tasks/" + done + "/complete");

		// 2 + 2 + 0 (past its estimate) = 4 Pomodoros, 3 short breaks with the defaults.
		MvcTestResult result = estimation("");
		assertThat(result).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.pendingTasks").isEqualTo(3);
			assertThat(body).extractingPath("$.remainingPomodoros").isEqualTo(4);
			assertThat(body).extractingPath("$.shortBreaks").isEqualTo(3);
			assertThat(body).extractingPath("$.longBreaks").isEqualTo(0);
			assertThat(body).extractingPath("$.totalMinutes").isEqualTo(115);
		});
		OffsetDateTime finishAt = OffsetDateTime.parse(json(result, "$.finishAt"));
		assertThat(Duration.between(OffsetDateTime.now(), finishAt)).isBetween(Duration.ofMinutes(114),
				Duration.ofMinutes(116));
		assertThat(finishAt.getOffset().getTotalSeconds()).isEqualTo(-6 * 3600);
	}

	@Test
	void usesTheUsersSettings() {
		mvc.patch().uri("/api/v1/pomodoro/settings").header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"focusMinutes\": 50, \"shortBreakMinutes\": 10, \"longBreakMinutes\": 30, \"longBreakInterval\": 2}")
				.exchange();
		createTask(createProject("Uno"), 3);

		// 3 * 50 + 1 short (10) + 1 long (30).
		assertThat(estimation("")).bodyJson().extractingPath("$.totalMinutes").isEqualTo(190);
	}

	@Test
	void canBeLimitedToOneProject() {
		String first = createProject("Uno");
		createTask(first, 2);
		createTask(createProject("Dos"), 5);

		assertThat(estimation("?projectId=" + first)).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.pendingTasks").isEqualTo(1);
			assertThat(body).extractingPath("$.remainingPomodoros").isEqualTo(2);
		});
		assertThat(estimation("")).bodyJson().extractingPath("$.remainingPomodoros").isEqualTo(7);
	}

	@Test
	void leavesOutDeletedProjectsAndOtherUsers() {
		String deleted = createProject("Borrado");
		createTask(deleted, 5);
		mvc.delete().uri("/api/v1/projects/" + deleted).header(authorization(), bearer(token)).exchange();

		assertThat(estimation("")).bodyJson().extractingPath("$.remainingPomodoros").isEqualTo(0);
		assertThat(mvc.get().uri("/api/v1/metrics/estimation?projectId=" + deleted)
				.header(authorization(), bearer(token))).hasStatus(HttpStatus.NOT_FOUND);
	}

	private MvcTestResult estimation(String query) {
		return mvc.get().uri("/api/v1/metrics/estimation" + query).header(authorization(), bearer(token)).exchange();
	}

	private String createProject(String name) {
		return json(mvc.post().uri("/api/v1/projects").header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"" + name + "\"}").exchange(), "$.id");
	}

	private String createTask(String projectId, int estimated) {
		return json(mvc.post().uri("/api/v1/projects/" + projectId + "/tasks").header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\": \"Tarea\", \"estimatedPomodoros\": " + estimated + "}").exchange(), "$.id");
	}

	private void post(String uri) {
		mvc.post().uri(uri).header(authorization(), bearer(token)).exchange();
	}

}
