package com.jimmyerc.ftask.goal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class RecurringGoalsTest extends GoalApiTest {

	@Test
	void aNewYearStartsWithTheRecurringItemsPending() {
		createYear(2027);
		section(2027, "Vacía");
		String gifts = section(2027, "Regalos");
		patch("/goal-sections/" + gifts, "{\"icon\": \"🎁\"}");
		String gift = recurring(gifts, "Regalo a mamá", "2027-05-10");
		patch("/goal-items/" + gift, "{\"done\": true}");
		item(gifts, "Solo este año");

		assertThat(createYear(2028)).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.total").isEqualTo(1);
			assertThat(body).extractingPath("$.done").isEqualTo(0);
			assertThat(body).extractingPath("$.sections.length()").isEqualTo(1);
			assertThat(body).extractingPath("$.sections[0].name").isEqualTo("Regalos");
			assertThat(body).extractingPath("$.sections[0].icon").isEqualTo("🎁");
			assertThat(body).extractingPath("$.sections[0].items[0].title").isEqualTo("Regalo a mamá");
			assertThat(body).extractingPath("$.sections[0].items[0].date").isEqualTo("2028-05-10");
			assertThat(body).extractingPath("$.sections[0].items[0].recurring").isEqualTo(true);
		});
		assertThat(get("/goal-lists/2027")).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.total").isEqualTo(2);
			assertThat(body).extractingPath("$.done").isEqualTo(1);
		});
	}

	@Test
	void aSubsectionBringsItsSectionButNotTheOtherItems() {
		createYear(2027);
		String books = section(2027, "Libros / Mangas");
		item(books, "Suelto");
		subsection(2027, books, "Libros");
		recurring(subsection(2027, books, "Mangas"), "Releer Dr. Stone", null);

		assertThat(createYear(2028)).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.sections[0].items.length()").isEqualTo(0);
			assertThat(body).extractingPath("$.sections[0].subsections[*].name").asArray().containsExactly("Mangas");
			assertThat(body).extractingPath("$.sections[0].subsections[0].items[0].date").isNull();
		});
	}

	@Test
	void copiesFromTheLatestEarlierYearOnly() {
		clock.stopAt(Instant.parse("2024-06-01T12:00:00Z"));
		createYear(2024);
		recurring(section(2024, "Vieja"), "De 2024", null);
		createYear(2026);
		jdbc.update("DELETE FROM goal_sections WHERE list_id = (SELECT id FROM goal_lists WHERE year = 2026)");
		recurring(section(2026, "Nueva"), "De 2026", "2026-02-28");
		createYear(2030);
		recurring(section(2030, "Futura"), "De 2030", null);

		assertThat(createYear(2028)).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.sections[*].name").asArray().containsExactly("Nueva");
			assertThat(body).extractingPath("$.sections[0].items[0].date").isEqualTo("2028-02-28");
		});
	}

	@Test
	void theLeapDayMovesToTheLastDayOfFebruary() {
		createYear(2028);
		recurring(section(2028, "Regalos"), "Cumpleaños", "2028-02-29");

		assertThat(createYear(2029)).bodyJson().extractingPath("$.sections[0].items[0].date").isEqualTo("2029-02-28");
	}

	@Test
	void anotherUsersItemsAreNotCopied() {
		createYear(2027);
		recurring(section(2027, "Regalos"), "Ajeno", null);
		token = accessTokenOf("other@example.com");

		assertThat(createYear(2028)).bodyJson().extractingPath("$.total").isEqualTo(0);
	}

	private String recurring(String sectionId, String title, String date) {
		String dateJson = date == null ? "null" : "\"" + date + "\"";
		return json(send("/goal-sections/" + sectionId + "/items", """
				{"title": "%s", "date": %s, "recurring": true}
				""".formatted(title, dateJson)), "$.id");
	}

}
