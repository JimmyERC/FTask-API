package com.jimmyerc.ftask.metrics;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.support.IntegrationTest;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class MetricsTimelineTest extends IntegrationTest {

	private static final ZoneId EL_SALVADOR = ZoneId.of("America/El_Salvador");

	private String token;

	@BeforeEach
	void signIn() {
		token = accessTokenOf("jimmy@example.com");
	}

	@Test
	void theWeekHasSevenDaysAndIsTheDefault() {
		assertThat(timeline("")).hasStatus(HttpStatus.OK).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.period").isEqualTo("WEEK");
			assertThat(body).extractingPath("$.timezone").isEqualTo("America/El_Salvador");
			assertThat(body).extractingPath("$.granularity").isEqualTo("DAY");
			assertThat(body).extractingPath("$.points.length()").isEqualTo(7);
			assertThat(body).extractingPath("$.points[0].focusSeconds").isEqualTo(0);
		});
	}

	@Test
	void eachSessionCountsInTheUsersLocalDay() {
		String task = createTask();
		LocalDate today = LocalDate.now(EL_SALVADOR);
		// 23:30 in El Salvador is already the next day in UTC.
		session(task, today, "23:30", 25, "COMPLETED");
		session(task, today, "00:10", 10, "INTERRUPTED");

		assertThat(timeline("?period=TODAY")).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.points.length()").isEqualTo(1);
			assertThat(body).extractingPath("$.points[0].date").isEqualTo(today.toString());
			assertThat(body).extractingPath("$.points[0].completedPomodoros").isEqualTo(1);
			assertThat(body).extractingPath("$.points[0].focusMinutes").isEqualTo(35);
			assertThat(body).extractingPath("$.points[0].focusSeconds").isEqualTo(35 * 60);
		});
	}

	@Test
	void theYearGoesByMonth() {
		LocalDate today = LocalDate.now(EL_SALVADOR);
		session(createTask(), today, "12:00", 25, "COMPLETED");
		int month = today.getMonthValue() - 1;

		assertThat(timeline("?period=YEAR")).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.granularity").isEqualTo("MONTH");
			assertThat(body).extractingPath("$.points.length()").isEqualTo(12);
			assertThat(body).extractingPath("$.points[" + month + "].date")
					.isEqualTo(today.withDayOfMonth(1).toString());
			assertThat(body).extractingPath("$.points[" + month + "].completedPomodoros").isEqualTo(1);
		});
	}

	@Test
	void onlyTheUsersOwnSessionsCount() {
		session(createTask(), LocalDate.now(EL_SALVADOR), "12:00", 25, "COMPLETED");

		assertThat(mvc.get().uri("/api/v1/metrics/timeline?period=TODAY").header(authorization(),
				bearer(accessTokenOf("other@example.com"))))
				.bodyJson().extractingPath("$.points[0].completedPomodoros").isEqualTo(0);
	}

	@Test
	void rejectsAnUnknownPeriodAndAnonymousUsers() {
		assertThat(timeline("?period=DECADE")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(mvc.get().uri("/api/v1/metrics/timeline")).hasStatus(HttpStatus.UNAUTHORIZED);
	}

	private MvcTestResult timeline(String query) {
		return mvc.get().uri("/api/v1/metrics/timeline" + query).header(authorization(), bearer(token)).exchange();
	}

	private String createTask() {
		String project = json(mvc.post().uri("/api/v1/projects").header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Uno\"}").exchange(), "$.id");
		return json(mvc.post().uri("/api/v1/projects/" + project + "/tasks").header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Tarea\"}").exchange(), "$.id");
	}

	/** Straight to the table: the API rejects sessions that end in the future. */
	private void session(String task, LocalDate day, String time, int minutes, String status) {
		jdbc.update("""
				INSERT INTO pomodoro_sessions (id, user_id, task_id, started_at, ended_at, status, created_at)
				SELECT gen_random_uuid(), user_id, id, at, at + make_interval(mins => ?), ?, now()
				FROM tasks, LATERAL (SELECT ?::timestamp AT TIME ZONE 'America/El_Salvador' AS at) start
				WHERE id = ?::uuid
				""", minutes, status, day + " " + time, task);
	}

}
