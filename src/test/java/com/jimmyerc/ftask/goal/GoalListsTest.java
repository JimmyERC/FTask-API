package com.jimmyerc.ftask.goal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class GoalListsTest extends GoalApiTest {

	@Test
	void oneListPerYear() {
		assertThat(createYear(2027)).hasStatus(HttpStatus.CREATED).hasHeader("Location", "/api/v1/goal-lists/2027")
				.bodyJson().extractingPath("$.total").isEqualTo(0);
		assertThat(createYear(2027)).hasStatus(HttpStatus.CONFLICT);
		assertThat(createYear(1999)).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(send("/goal-lists", "{}")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(get("/goal-lists/2030")).hasStatus(HttpStatus.NOT_FOUND);
	}

	@Test
	void countsTheItemsAndTheProgressOfEachYear() {
		createYear(2026);
		createYear(2027);
		String books = section(2027, "Libros");
		String novels = subsection(2027, books, "Novelas");
		item(books, "Leer Hábitos Atómicos");
		String done = item(novels, "Leer El Nombre del Viento");
		patch("/goal-items/" + done, "{\"done\": true}");

		assertThat(get("/goal-lists")).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$[*].year").asArray().containsExactly(2027, 2026);
			assertThat(body).extractingPath("$[*].total").asArray().containsExactly(2, 0);
			assertThat(body).extractingPath("$[*].done").asArray().containsExactly(1, 0);
		});
		assertThat(get("/goal-lists/2027")).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.total").isEqualTo(2);
			assertThat(body).extractingPath("$.done").isEqualTo(1);
			assertThat(body).extractingPath("$.sections[0].items[0].title").isEqualTo("Leer Hábitos Atómicos");
			assertThat(body).extractingPath("$.sections[0].subsections[0].name").isEqualTo("Novelas");
			assertThat(body).extractingPath("$.sections[0].subsections[0].items[0].done").isEqualTo(true);
		});
	}

	@Test
	void sectionsHaveOneLevelOfSubsections() {
		createYear(2026);
		createYear(2027);
		String books = section(2027, "Libros");
		String novels = subsection(2027, books, "Novelas");

		assertThat(send("/goal-lists/2027/sections", "{\"name\": \"X\", \"parentId\": \"" + novels + "\"}"))
				.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(send("/goal-lists/2026/sections", "{\"name\": \"X\", \"parentId\": \"" + books + "\"}"))
				.hasStatus(HttpStatus.NOT_FOUND);
		assertThat(send("/goal-lists/2027/sections", "{\"name\": \" \"}")).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void updatesAndReordersSections() {
		createYear(2027);
		String a = section(2027, "A");
		section(2027, "B");
		String c = section(2027, "C");

		assertThat(patch("/goal-sections/" + a, "{\"icon\": \"🎁\"}")).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.icon").isEqualTo("🎁");
			assertThat(body).extractingPath("$.name").isEqualTo("A");
		});
		assertThat(patch("/goal-sections/" + a, "{\"icon\": \"\"}")).bodyJson().extractingPath("$.icon").isNull();
		patch("/goal-sections/" + c, "{\"position\": 0}");

		assertThat(get("/goal-lists/2027")).bodyJson().extractingPath("$.sections[*].name").asArray()
				.containsExactly("C", "A", "B");
	}

	@Test
	void updatesOnlyTheItemFieldsSent() {
		createYear(2027);
		String gifts = section(2027, "Regalos");
		String id = json(send("/goal-sections/" + gifts + "/items",
				"{\"title\": \"Regalo\", \"date\": \"2027-05-10\", \"recurring\": true}"), "$.id");

		assertThat(patch("/goal-items/" + id, "{\"title\": \"Regalo del día de la madre\"}")).bodyJson()
				.satisfies(body -> {
					assertThat(body).extractingPath("$.title").isEqualTo("Regalo del día de la madre");
					assertThat(body).extractingPath("$.date").isEqualTo("2027-05-10");
					assertThat(body).extractingPath("$.recurring").isEqualTo(true);
				});
		assertThat(patch("/goal-items/" + id, "{\"date\": \"\", \"recurring\": false}")).bodyJson()
				.satisfies(body -> {
					assertThat(body).extractingPath("$.date").isNull();
					assertThat(body).extractingPath("$.recurring").isEqualTo(false);
				});
		assertThat(patch("/goal-items/" + id, "{\"date\": \"10 de mayo\"}")).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void reordersItemsAndMovesThemToAnotherSection() {
		createYear(2026);
		createYear(2027);
		String books = section(2027, "Libros");
		String varios = section(2027, "Varios");
		String a = item(books, "A");
		item(books, "B");
		item(varios, "C");
		patch("/goal-items/" + a, "{\"position\": 1}");
		assertThat(get("/goal-lists/2027")).bodyJson().extractingPath("$.sections[0].items[*].title").asArray()
				.containsExactly("B", "A");

		patch("/goal-items/" + a, "{\"sectionId\": \"" + varios + "\", \"position\": 0}");

		assertThat(get("/goal-lists/2027")).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.sections[0].items[*].title").asArray().containsExactly("B");
			assertThat(body).extractingPath("$.sections[1].items[*].title").asArray().containsExactly("A", "C");
		});
		assertThat(patch("/goal-items/" + a, "{\"sectionId\": \"" + section(2026, "Otra") + "\"}"))
				.hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void deletingDeletesTheContent() {
		createYear(2027);
		String books = section(2027, "Libros");
		item(subsection(2027, books, "Novelas"), "A");
		String loose = item(section(2027, "Varios"), "B");

		assertThat(delete("/goal-sections/" + books)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(get("/goal-lists/2027")).bodyJson().extractingPath("$.total").isEqualTo(1);
		assertThat(delete("/goal-items/" + loose)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(delete("/goal-lists/2027")).hasStatus(HttpStatus.NO_CONTENT);

		assertThat(get("/goal-lists")).bodyJson().extractingPath("$.length()").isEqualTo(0);
		assertThat(jdbc.queryForObject("SELECT count(*) FROM goal_items", Integer.class)).isZero();
	}

	@Test
	void anotherUsersGoalsAreNotFound() {
		createYear(2027);
		String books = section(2027, "Libros");
		String id = item(books, "A");
		token = accessTokenOf("other@example.com");

		assertThat(get("/goal-lists/2027")).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(patch("/goal-sections/" + books, "{\"name\": \"X\"}")).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(send("/goal-sections/" + books + "/items", "{\"title\": \"X\"}")).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(patch("/goal-items/" + id, "{\"done\": true}")).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(delete("/goal-items/" + id)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(createYear(2027)).hasStatus(HttpStatus.CREATED);
	}

}
