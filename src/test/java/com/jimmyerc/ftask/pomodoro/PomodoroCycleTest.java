package com.jimmyerc.ftask.pomodoro;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.support.IntegrationTest;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class PomodoroCycleTest extends IntegrationTest {

	private static final String CYCLE = "/api/v1/pomodoro/cycle";

	private String token;
	private Instant now;

	@BeforeEach
	void signIn() {
		token = accessTokenOf("jimmy@example.com");
		now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
		clock.stopAt(now);
	}

	@Test
	void aNewUserStartsAtTheFirstPomodoro() {
		assertCycle(cycle(), 1, 4, "SHORT", 30);
	}

	@Test
	void theLongBreakComesAfterTheConfiguredPomodorosAndThenACycleStarts() {
		for (int round = 1; round <= 3; round++) {
			assertThat(json(cycle(), "$.round").toString()).isEqualTo(String.valueOf(round));
			assertThat(completeOne()).hasStatus(HttpStatus.OK);
		}
		assertCycle(cycle(), 4, 4, "LONG", 30);

		assertCycle(completeOne(), 1, 4, "SHORT", 30);
	}

	@Test
	void theCycleStartsAgainOnlyOverTwiceTheLongBreak() {
		changeSettings("{\"longBreakMinutes\": 20}");
		completeOne();
		Instant end = now;

		moveTo(end.plus(Duration.ofMinutes(40)));
		assertCycle(cycle(), 2, 4, "SHORT", 40);

		moveTo(end.plus(Duration.ofMinutes(41)));
		assertCycle(cycle(), 1, 4, "SHORT", 40);
		// The one that starts now is the first of the new cycle.
		assertCycle(completeOne(), 2, 4, "SHORT", 40);
	}

	@Test
	void copiesSentAtOnceCountOnce() {
		Instant start = now.minus(Duration.ofMinutes(25));
		try (ExecutorService senders = Executors.newFixedThreadPool(4)) {
			for (int i = 0; i < 4; i++) {
				senders.submit(() -> complete(start, now));
			}
		}

		assertCycle(cycle(), 2, 4, "SHORT", 30);
	}

	@Test
	void resetLeavesTheSessionsAndTheMetricsAsTheyWere() {
		String taskId = json(send("/api/v1/tasks", "{\"name\": \"Tarea\"}"), "$.id");
		assertThat(send("/api/v1/tasks/" + taskId + "/sessions", """
				{"startedAt": "%s", "endedAt": "%s", "status": "COMPLETED"}
				""".formatted(now.minus(Duration.ofMinutes(25)), now))).hasStatus(HttpStatus.CREATED);
		completeOne();
		String metrics = metrics();
		assertThat(metrics).contains("\"completedPomodoros\":1");

		assertCycle(send(CYCLE + "/reset", ""), 1, 4, "SHORT", 30);

		assertCycle(cycle(), 1, 4, "SHORT", 30);
		assertThat(metrics()).isEqualTo(metrics);
		assertThat(jdbc.queryForObject("SELECT count(*) FROM pomodoro_sessions", Integer.class)).isEqualTo(1);
		assertThat(jdbc.queryForObject("SELECT completed_pomodoros FROM tasks", Integer.class)).isEqualTo(1);
	}

	@Test
	void resetWorksWithoutPomodoros() {
		assertCycle(send(CYCLE + "/reset", ""), 1, 4, "SHORT", 30);
	}

	@Test
	void eachUserHasTheirOwnCycle() {
		completeOne();
		clock.reset();
		token = accessTokenOf("other@example.com");

		assertCycle(cycle(), 1, 4, "SHORT", 30);
	}

	@Test
	void validatesTheRequest() {
		assertThat(complete(now, now.minusSeconds(60))).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(complete(now, now.plus(Duration.ofHours(1)))).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(send(CYCLE + "/completed", "{}")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(mvc.get().uri(CYCLE)).hasStatus(HttpStatus.UNAUTHORIZED);
	}

	/** Starts one now and moves the clock to its end. */
	private MvcTestResult completeOne() {
		Instant start = now;
		moveTo(start.plus(Duration.ofMinutes(25)));
		return complete(start, now);
	}

	private void moveTo(Instant instant) {
		now = instant;
		clock.stopAt(instant);
	}

	private MvcTestResult cycle() {
		return mvc.get().uri(CYCLE).header(authorization(), bearer(token)).exchange();
	}

	private MvcTestResult complete(Instant startedAt, Instant endedAt) {
		return send(CYCLE + "/completed", """
				{"startedAt": "%s", "endedAt": "%s"}
				""".formatted(startedAt, endedAt));
	}

	private MvcTestResult send(String uri, String body) {
		return mvc.post().uri(uri).header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content(body).exchange();
	}

	private void changeSettings(String body) {
		assertThat(mvc.patch().uri("/api/v1/pomodoro/settings").header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content(body)).hasStatus(HttpStatus.OK);
	}

	private String metrics() {
		MvcTestResult result = mvc.get().uri("/api/v1/metrics?period=YEAR").header(authorization(), bearer(token))
				.exchange();
		assertThat(result).hasStatus(HttpStatus.OK);
		return new String(result.getResponse().getContentAsByteArray());
	}

	private static void assertCycle(MvcTestResult result, int round, int interval, String nextBreak, int idleLimit) {
		assertThat(result).hasStatus(HttpStatus.OK).bodyJson().isStrictlyEqualTo("""
				{"round": %d, "interval": %d, "nextBreak": "%s", "idleLimitMinutes": %d}
				""".formatted(round, interval, nextBreak, idleLimit));
	}

}
