package com.jimmyerc.ftask.pomodoro;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class PomodoroSettingsTest extends IntegrationTest {

	private static final String SETTINGS = "/api/v1/pomodoro/settings";

	private String token;

	@BeforeEach
	void signIn() {
		token = accessTokenOf("jimmy@example.com");
	}

	@Test
	void startsWithTheDefaults() {
		assertThat(mvc.get().uri(SETTINGS).header(authorization(), bearer(token)))
				.hasStatus(HttpStatus.OK)
				.bodyJson().satisfies(body -> {
					assertThat(body).extractingPath("$.focusMinutes").isEqualTo(25);
					assertThat(body).extractingPath("$.shortBreakMinutes").isEqualTo(5);
					assertThat(body).extractingPath("$.longBreakMinutes").isEqualTo(15);
					assertThat(body).extractingPath("$.longBreakInterval").isEqualTo(4);
					assertThat(body).extractingPath("$.autoCompleteTasks").isEqualTo(false);
					assertThat(body).extractingPath("$.autoStartBreaks").isEqualTo(false);
					assertThat(body).extractingPath("$.autoStartFocus").isEqualTo(false);
				});
	}

	@Test
	void updatesOnlyTheFieldsSent() {
		assertThat(patch("""
				{"focusMinutes": 50, "autoStartBreaks": true}
				""")).hasStatus(HttpStatus.OK)
				.bodyJson().satisfies(body -> {
					assertThat(body).extractingPath("$.focusMinutes").isEqualTo(50);
					assertThat(body).extractingPath("$.autoStartBreaks").isEqualTo(true);
					assertThat(body).extractingPath("$.shortBreakMinutes").isEqualTo(5);
					assertThat(body).extractingPath("$.autoStartFocus").isEqualTo(false);
				});

		assertThat(mvc.get().uri(SETTINGS).header(authorization(), bearer(token)))
				.bodyJson().extractingPath("$.focusMinutes").isEqualTo(50);
	}

	@Test
	void acceptsUpToFiveHours() {
		assertThat(patch("""
				{"focusMinutes": 300, "shortBreakMinutes": 300, "longBreakMinutes": 300, "longBreakInterval": 10}
				""")).hasStatus(HttpStatus.OK);
	}

	@Test
	void rejectsValuesOutOfRange() {
		assertThat(patch("""
				{"focusMinutes": 301}
				""")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(patch("""
				{"shortBreakMinutes": 0}
				""")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(patch("""
				{"longBreakInterval": 11}
				""")).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void eachUserHasTheirOwnSettings() {
		patch("""
				{"focusMinutes": 45}
				""");

		assertThat(mvc.get().uri(SETTINGS).header(authorization(), bearer(accessTokenOf("other@example.com"))))
				.bodyJson().extractingPath("$.focusMinutes").isEqualTo(25);
	}

	private MvcTestResult patch(String json) {
		return mvc.patch().uri(SETTINGS).header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content(json).exchange();
	}

}
