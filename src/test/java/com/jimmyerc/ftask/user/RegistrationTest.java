package com.jimmyerc.ftask.user;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.support.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class RegistrationTest extends IntegrationTest {

	@Test
	void createsAnUnverifiedUserWithoutExposingThePassword() {
		assertThat(register("Jimmy@Example.com"))
				.hasStatus(HttpStatus.CREATED)
				.hasHeader("Location", "/api/v1/users/me")
				.bodyJson()
				.satisfies(body -> {
					assertThat(body).extractingPath("$.email").isEqualTo("jimmy@example.com");
					assertThat(body).extractingPath("$.emailVerified").isEqualTo(false);
					assertThat(body).extractingPath("$.timezone").isEqualTo("America/El_Salvador");
					assertThat(body).doesNotHavePath("$.password");
					assertThat(body).doesNotHavePath("$.passwordHash");
				});

		String hash = jdbc.queryForObject("SELECT password_hash FROM users", String.class);
		assertThat(hash).startsWith("$2").doesNotContain(PASSWORD);
	}

	@Test
	void createsDefaultPomodoroSettings() {
		register("jimmy@example.com");

		Map<String, Object> settings = jdbc.queryForMap("SELECT * FROM pomodoro_settings");
		assertThat(settings).containsEntry("focus_minutes", 25)
				.containsEntry("short_break_minutes", 5)
				.containsEntry("long_break_minutes", 15)
				.containsEntry("long_break_interval", 4)
				.containsEntry("auto_complete_tasks", false)
				.containsEntry("auto_start_breaks", false)
				.containsEntry("auto_start_focus", false);
	}

	@Test
	void sendsAVerificationCode() {
		register("jimmy@example.com");

		assertThat(emails.sentTo("jimmy@example.com")).hasSize(1);
		assertThat(emails.lastCodeSentTo("jimmy@example.com")).hasSize(6);
	}

	@Test
	void rejectsADuplicateEmailIgnoringCase() {
		register("jimmy@example.com");

		assertThat(register("JIMMY@example.com")).hasStatus(HttpStatus.CONFLICT);
	}

	@Test
	void listsTheInvalidFields() {
		assertThat(post("/api/v1/auth/register", """
				{"email": "not-an-email", "username": "", "password": "short"}
				"""))
				.hasStatus(HttpStatus.BAD_REQUEST)
				.bodyJson().extractingPath("$.errors[*].field").asArray()
				.contains("email", "username", "password");
	}

	@Test
	void rejectsAnUnknownTimezone() {
		assertThat(post("/api/v1/auth/register", """
				{"email": "jimmy@example.com", "username": "jimmy", "password": "Secreta123", "timezone": "Mars/Base"}
				""")).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void usesTheDefaultTimezoneWhenMissing() {
		assertThat(post("/api/v1/auth/register", """
				{"email": "jimmy@example.com", "username": "jimmy", "password": "Secreta123"}
				"""))
				.hasStatus(HttpStatus.CREATED)
				.bodyJson().extractingPath("$.timezone").isEqualTo("America/El_Salvador");
	}

}
