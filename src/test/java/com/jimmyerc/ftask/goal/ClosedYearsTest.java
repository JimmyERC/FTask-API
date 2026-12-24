package com.jimmyerc.ftask.goal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

/** The user is in El Salvador (UTC-6): 2027 ends at 2028-01-01T06:00Z. */
class ClosedYearsTest extends GoalApiTest {

	private static final Instant LAST_SECOND = Instant.parse("2028-01-01T05:59:59Z");
	private static final Instant NEW_YEAR = Instant.parse("2028-01-01T06:00:00Z");
	private static final String TASKS = "{\"tasks\": [{\"name\": \"Clase 1\", \"estimatedPomodoros\": 1}]}";

	private String section;

	@BeforeEach
	void createList() {
		createYear(2027);
		section = section(2027, "Estudio");
	}

	@Test
	void theListClosesWhenTheYearEndsForTheUser() {
		String id = item(section, "Leer");

		clock.stopAt(LAST_SECOND);
		assertThat(patch("/goal-items/" + id, "{\"done\": true}")).hasStatus(HttpStatus.OK);
		assertThat(get("/goal-lists/2027")).bodyJson().extractingPath("$.closed").isEqualTo(false);

		clock.stopAt(NEW_YEAR);
		assertThat(patch("/goal-items/" + id, "{\"done\": false}")).hasStatus(HttpStatus.CONFLICT);
		assertThat(get("/goal-lists/2027")).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.closed").isEqualTo(true);
			assertThat(body).extractingPath("$.done").isEqualTo(1);
			assertThat(body).extractingPath("$.sections[0].items[0].title").isEqualTo("Leer");
		});
	}

	@Test
	void nothingInAClosedListCanChange() {
		String id = item(section, "Leer");
		String project = json(send("/projects", "{\"name\": \"Libros\"}"), "$.id");
		clock.stopAt(NEW_YEAR);

		assertThat(delete("/goal-lists/2027")).hasStatus(HttpStatus.CONFLICT);
		assertThat(send("/goal-lists/2027/sections", "{\"name\": \"X\"}")).hasStatus(HttpStatus.CONFLICT);
		assertThat(patch("/goal-sections/" + section, "{\"name\": \"X\"}")).hasStatus(HttpStatus.CONFLICT);
		assertThat(delete("/goal-sections/" + section)).hasStatus(HttpStatus.CONFLICT);
		assertThat(send("/goal-sections/" + section + "/items", "{\"title\": \"X\"}")).hasStatus(HttpStatus.CONFLICT);
		assertThat(patch("/goal-items/" + id, "{\"title\": \"X\"}")).hasStatus(HttpStatus.CONFLICT);
		assertThat(delete("/goal-items/" + id)).hasStatus(HttpStatus.CONFLICT);
		assertThat(send("/goal-items/" + id + "/convert-to-project", TASKS)).hasStatus(HttpStatus.CONFLICT);
		assertThat(send("/goal-items/" + id + "/convert-to-task",
				"{\"projectId\": \"" + project + "\", \"estimatedPomodoros\": 1}")).hasStatus(HttpStatus.CONFLICT);
		assertThat(get("/goal-lists/2027")).bodyJson().extractingPath("$.total").isEqualTo(1);
	}

	@Test
	void pastYearsCannotBeCreatedButCanBeListed() {
		clock.stopAt(NEW_YEAR);

		assertThat(createYear(2026)).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(createYear(2028)).hasStatus(HttpStatus.CREATED);
		assertThat(get("/goal-lists")).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$[*].year").asArray().containsExactly(2028, 2027);
			assertThat(body).extractingPath("$[*].closed").asArray().containsExactly(false, true);
		});
	}

	@Test
	void aProjectReopenedNextYearStaysDoneInTheClosedList() {
		String project = convertedProject();
		send("/projects/" + project + "/complete", "");
		clock.stopAt(NEW_YEAR);

		// Nobody read the list between both changes.
		send("/projects/" + project + "/reopen", "");

		assertThat(get("/goal-lists/2027")).bodyJson().extractingPath("$.done").isEqualTo(1);
	}

	@Test
	void aProjectCompletedNextYearStaysPendingInTheClosedList() {
		String project = convertedProject();
		clock.stopAt(NEW_YEAR);

		send("/projects/" + project + "/complete", "");

		assertThat(get("/goal-lists/2027")).bodyJson().extractingPath("$.done").isEqualTo(0);
	}

	@Test
	void aProjectDeletedNextYearKeepsWhatWasDone() {
		String project = convertedProject();
		send("/projects/" + project + "/complete", "");
		clock.stopAt(NEW_YEAR);

		delete("/projects/" + project);

		assertThat(get("/goal-lists/2027")).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.done").isEqualTo(1);
			assertThat(body).extractingPath("$.sections[0].items[0].projectId").isNull();
		});
	}

	@Test
	void aTaskCompletedByItsLastPomodoroCountsBeforeTheYearEnds() {
		String project = json(send("/projects", "{\"name\": \"Universidad\"}"), "$.id");
		String task = json(send("/goal-items/" + item(section, "Estudiar") + "/convert-to-task",
				"{\"projectId\": \"" + project + "\", \"estimatedPomodoros\": 1}"), "$.taskId");
		patch("/pomodoro/settings", "{\"autoCompleteTasks\": true}");
		assertThat(send("/tasks/" + task + "/sessions", """
				{"startedAt": "2026-12-24T11:00:00Z", "endedAt": "2026-12-24T11:25:00Z", "status": "COMPLETED"}
				""")).hasStatus(HttpStatus.CREATED);
		clock.stopAt(NEW_YEAR);

		send("/tasks/" + task + "/reopen", "");

		assertThat(get("/goal-lists/2027")).bodyJson().extractingPath("$.done").isEqualTo(1);
	}

	@Test
	void aTaskCompletedWithItsProjectCountsToo() {
		String project = json(send("/projects", "{\"name\": \"Universidad\"}"), "$.id");
		send("/goal-items/" + item(section, "Estudiar") + "/convert-to-task",
				"{\"projectId\": \"" + project + "\", \"estimatedPomodoros\": 1}");
		send("/projects/" + project + "/complete", "");
		clock.stopAt(NEW_YEAR);

		send("/projects/" + project + "/reopen", "");

		assertThat(get("/goal-lists/2027")).bodyJson().extractingPath("$.done").isEqualTo(1);
	}

	@Test
	void recurringItemsStillComeFromAClosedList() {
		send("/goal-sections/" + section + "/items", "{\"title\": \"Regalo\", \"recurring\": true}");
		clock.stopAt(NEW_YEAR);

		assertThat(createYear(2028)).bodyJson().extractingPath("$.sections[0].items[0].title").isEqualTo("Regalo");
	}

	private String convertedProject() {
		return json(send("/goal-items/" + item(section, "Curso") + "/convert-to-project", TASKS), "$.projectId");
	}

}
