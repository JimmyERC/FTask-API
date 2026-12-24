package com.jimmyerc.ftask.week;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.support.IntegrationTest;
import com.jimmyerc.ftask.week.domain.model.Week;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class WeekItemsTest extends IntegrationTest {

	private static final String ITEMS = "/api/v1/week/items";

	private String token;
	private Week week;

	@BeforeEach
	void signIn() {
		token = accessTokenOf("jimmy@example.com");
		week = Week.at(Instant.now(), ZoneId.of("America/El_Salvador"));
	}

	@Test
	void createsAnItemInTheGeneralList() {
		assertThat(create("""
				{"title": " Estudiar POO para el examen ", "date": "2026-12-30"}
				""")).hasStatus(HttpStatus.CREATED).bodyJson().satisfies(body -> {
					assertThat(body).extractingPath("$.title").isEqualTo("Estudiar POO para el examen");
					assertThat(body).extractingPath("$.date").isEqualTo("2026-12-30");
					assertThat(body).extractingPath("$.category").isEqualTo("GENERAL");
					assertThat(body).extractingPath("$.done").isEqualTo(false);
				});
		assertThat(get("")).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.from").isEqualTo(week.monday().toString());
			assertThat(body).extractingPath("$.to").isEqualTo(week.sunday().toString());
			assertThat(body).extractingPath("$.items.length()").isEqualTo(1);
		});
	}

	@Test
	void validatesTheFields() {
		assertThat(create("{\"title\": \" \"}")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(create("{\"title\": \"A\", \"date\": \"mañana\"}")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(create("{\"title\": \"A\", \"category\": \"URGENT\"}")).hasStatus(HttpStatus.BAD_REQUEST);
		String id = item("A");
		assertThat(patch(id, "{\"title\": \" \"}")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(patch(id, "{\"position\": -1}")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(get("?week=NEXT")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(mvc.get().uri(ITEMS)).hasStatus(HttpStatus.UNAUTHORIZED);
	}

	@Test
	void updatesOnlyTheFieldsSentAndRemovesAnEmptyDate() {
		String id = json(create("{\"title\": \"A\", \"date\": \"2026-12-30\"}"), "$.id");

		assertThat(patch(id, "{\"title\": \"B\"}")).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.title").isEqualTo("B");
			assertThat(body).extractingPath("$.date").isEqualTo("2026-12-30");
		});
		assertThat(patch(id, "{\"date\": \"2026-02-31\"}")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(patch(id, "{\"date\": \"\"}")).bodyJson().extractingPath("$.date").isNull();
	}

	@Test
	void marksAndUnmarks() {
		String id = item("A");

		assertThat(patch(id, "{\"done\": true}")).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.done").isEqualTo(true);
			assertThat(body).extractingPath("$.doneAt").isNotNull();
		});
		assertThat(patch(id, "{\"done\": false}")).bodyJson().extractingPath("$.doneAt").isNull();
	}

	@Test
	void theUserChoosesTheOrder() {
		item("A");
		item("B");
		String c = item("C");

		patch(c, "{\"position\": 0}");
		assertThat(get("")).bodyJson().extractingPath("$.items[*].title").asArray().containsExactly("C", "A", "B");

		patch(c, "{\"position\": 99}");
		assertThat(get("")).bodyJson().extractingPath("$.items[*].title").asArray().containsExactly("A", "B", "C");
	}

	@Test
	void classifyingMovesTheItemToTheEndOfTheCategory() {
		String a = item("A");
		String b = item("B");
		patch(a, "{\"category\": \"ESSENTIAL\"}");

		assertThat(patch(b, "{\"category\": \"ESSENTIAL\"}")).bodyJson().extractingPath("$.position").isEqualTo(1);
		assertThat(get("")).bodyJson().extractingPath("$.items[?(@.category == 'ESSENTIAL')].title").asArray()
				.containsExactly("A", "B");
	}

	@Test
	void whatWasDoneLastWeekLeavesAndTheRestStays() {
		String done = item("Hecha");
		String pending = item("Pendiente");
		createdAt(done, week.previous().start());
		createdAt(pending, week.previous().start());
		doneAt(done, week.start().minusSeconds(1));
		item("Nueva");

		assertThat(get("")).bodyJson().extractingPath("$.items[*].title").asArray()
				.containsExactly("Pendiente", "Nueva");
		assertThat(get("?week=PREVIOUS")).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.from").isEqualTo(week.previous().monday().toString());
			assertThat(body).extractingPath("$.items[*].title").asArray().containsExactly("Hecha", "Pendiente");
			assertThat(body).extractingPath("$.items[*].done").asArray().containsExactly(true, false);
		});
	}

	@Test
	void thePreviousWeekShowsAsPendingWhatWasDoneLater() {
		String id = item("Tarde");
		createdAt(id, week.previous().start());
		patch(id, "{\"done\": true}");

		assertThat(get("?week=PREVIOUS")).bodyJson().extractingPath("$.items[0].done").isEqualTo(false);
		assertThat(get("")).bodyJson().extractingPath("$.items[0].done").isEqualTo(true);
	}

	@Test
	void deletesWhatWasDoneBeforeThePreviousWeek() {
		String old = item("Vieja");
		String last = item("De la semana pasada");
		doneAt(old, week.previous().start().minusSeconds(1));
		doneAt(last, week.previous().start().plus(Duration.ofHours(1)));

		get("");

		assertThat(jdbc.queryForList("SELECT title FROM week_items", String.class))
				.containsExactly("De la semana pasada");
	}

	@Test
	void deletesAnItem() {
		String id = item("A");

		assertThat(mvc.delete().uri(ITEMS + "/" + id).header(authorization(), bearer(token)))
				.hasStatus(HttpStatus.NO_CONTENT);
		assertThat(get("")).bodyJson().extractingPath("$.items.length()").isEqualTo(0);
	}

	@Test
	void anotherUsersItemIsNotFound() {
		String id = item("Mía");
		token = accessTokenOf("other@example.com");

		assertThat(patch(id, "{\"done\": true}")).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(mvc.delete().uri(ITEMS + "/" + id).header(authorization(), bearer(token)))
				.hasStatus(HttpStatus.NOT_FOUND);
		assertThat(get("")).bodyJson().extractingPath("$.items.length()").isEqualTo(0);
	}

	private String item(String title) {
		return json(create("{\"title\": \"" + title + "\"}"), "$.id");
	}

	private void doneAt(String id, Instant instant) {
		jdbc.update("UPDATE week_items SET done_at = ? WHERE id = ?", Timestamp.from(instant), UUID.fromString(id));
	}

	private void createdAt(String id, Instant instant) {
		jdbc.update("UPDATE week_items SET created_at = ? WHERE id = ?", Timestamp.from(instant), UUID.fromString(id));
	}

	private MvcTestResult create(String body) {
		return mvc.post().uri(ITEMS).header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content(body).exchange();
	}

	private MvcTestResult patch(String id, String body) {
		return mvc.patch().uri(ITEMS + "/" + id).header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content(body).exchange();
	}

	private MvcTestResult get(String query) {
		return mvc.get().uri(ITEMS + query).header(authorization(), bearer(token)).exchange();
	}

}
