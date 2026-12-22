package com.jimmyerc.ftask.project;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class ProjectCrudTest extends IntegrationTest {

	private static final String PROJECTS = "/api/v1/projects";

	private String token;

	@BeforeEach
	void signIn() {
		token = accessTokenOf("jimmy@example.com");
	}

	@Test
	void createsAPendingProject() {
		MvcTestResult result = create(token, "FTask API", "Backend de FTask");

		assertThat(result).hasStatus(HttpStatus.CREATED)
				.bodyJson()
				.satisfies(body -> {
					assertThat(body).extractingPath("$.name").isEqualTo("FTask API");
					assertThat(body).extractingPath("$.description").isEqualTo("Backend de FTask");
					assertThat(body).extractingPath("$.status").isEqualTo("PENDING");
					assertThat(body).extractingPath("$.completedAt").isNull();
				});
		assertThat(result).hasHeader("Location", PROJECTS + "/" + json(result, "$.id"));
	}

	@Test
	void validatesTheFields() {
		assertThat(create(token, "  ", null)).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(create(token, "x".repeat(101), null)).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void listsOnlyTheUsersProjectsAndFiltersByStatus() {
		create(token, "Uno", null);
		create(token, "Dos", null);
		create(accessTokenOf("other@example.com"), "Ajeno", null);

		assertThat(get(PROJECTS)).hasStatus(HttpStatus.OK)
				.bodyJson().extractingPath("$[*].name").asArray().containsExactly("Dos", "Uno");
		assertThat(get(PROJECTS + "?status=PENDING")).bodyJson().extractingPath("$.length()").isEqualTo(2);
		assertThat(get(PROJECTS + "?status=COMPLETED")).bodyJson().extractingPath("$.length()").isEqualTo(0);
		assertThat(get(PROJECTS + "?status=DONE")).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void anotherUsersProjectIsNotFound() {
		String foreignId = json(create(accessTokenOf("other@example.com"), "Ajeno", null), "$.id");

		assertThat(get(PROJECTS + "/" + foreignId)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(mvc.delete().uri(PROJECTS + "/" + foreignId).header(authorization(), bearer(token)))
				.hasStatus(HttpStatus.NOT_FOUND);
	}

	@Test
	void updatesOnlyTheFieldsSent() {
		String id = json(create(token, "FTask", "Descripción"), "$.id");

		assertThat(patch(id, """
				{"name": "FTask API"}
				""")).hasStatus(HttpStatus.OK)
				.bodyJson().satisfies(body -> {
					assertThat(body).extractingPath("$.name").isEqualTo("FTask API");
					assertThat(body).extractingPath("$.description").isEqualTo("Descripción");
				});

		assertThat(patch(id, """
				{"description": ""}
				""")).bodyJson().extractingPath("$.description").isNull();
	}

	@Test
	void deletedProjectsDisappear() {
		String id = json(create(token, "Borrar", null), "$.id");

		assertThat(mvc.delete().uri(PROJECTS + "/" + id).header(authorization(), bearer(token)))
				.hasStatus(HttpStatus.NO_CONTENT);

		assertThat(get(PROJECTS + "/" + id)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(get(PROJECTS)).bodyJson().extractingPath("$.length()").isEqualTo(0);
		assertThat(jdbc.queryForObject("SELECT count(*) FROM projects WHERE deleted_at IS NOT NULL", Integer.class))
				.isEqualTo(1);
	}

	@Test
	void requiresAuthentication() {
		assertThat(mvc.get().uri(PROJECTS)).hasStatus(HttpStatus.UNAUTHORIZED);
	}

	private MvcTestResult create(String accessToken, String name, String description) {
		String descriptionJson = description == null ? "null" : "\"" + description + "\"";
		return mvc.post().uri(PROJECTS).header(authorization(), bearer(accessToken))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name": "%s", "description": %s}
						""".formatted(name, descriptionJson))
				.exchange();
	}

	private MvcTestResult get(String uri) {
		return mvc.get().uri(uri).header(authorization(), bearer(token)).exchange();
	}

	private MvcTestResult patch(String id, String json) {
		return mvc.patch().uri(PROJECTS + "/" + id).header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content(json).exchange();
	}

}
