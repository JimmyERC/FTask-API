package com.jimmyerc.ftask.user;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.support.IntegrationTest;
import java.util.Base64;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class ProfileTest extends IntegrationTest {

	private static final String EMAIL = "jimmy@example.com";
	private static final byte[] PNG = Base64.getDecoder().decode(
			"iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==");

	private String token;

	@BeforeEach
	void signIn() {
		token = accessTokenOf(EMAIL);
	}

	@Test
	void updatesOnlyTheFieldsSent() {
		assertThat(patch("""
				{"username": "Jimmy ERC"}
				"""))
				.hasStatus(HttpStatus.OK)
				.bodyJson()
				.satisfies(body -> {
					assertThat(body).extractingPath("$.username").isEqualTo("Jimmy ERC");
					assertThat(body).extractingPath("$.timezone").isEqualTo("America/El_Salvador");
				});

		assertThat(patch("""
				{"timezone": "America/Mexico_City"}
				"""))
				.bodyJson().extractingPath("$.username").isEqualTo("Jimmy ERC");
	}

	@Test
	void rejectsInvalidValues() {
		assertThat(patch("""
				{"timezone": "Mars/Base"}
				""")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(patch("""
				{"username": "   "}
				""")).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void uploadsAndReplacesTheProfilePicture() {
		MvcTestResult first = upload(PNG);
		assertThat(first).hasStatus(HttpStatus.OK);
		assertThat(json(first, "$.profilePictureUrl").toString()).startsWith("http://storage.test/").endsWith(".png");

		upload(PNG);

		assertThat(storage.paths()).hasSize(1);
	}

	@Test
	void rejectsFilesThatAreNotImages() {
		assertThat(upload("hello".getBytes())).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void removesTheProfilePicture() {
		upload(PNG);

		assertThat(mvc.delete().uri("/api/v1/users/me/profile-picture").header(authorization(), bearer(token)))
				.hasStatus(HttpStatus.NO_CONTENT);

		assertThat(storage.paths()).isEmpty();
		assertThat(mvc.get().uri("/api/v1/users/me").header(authorization(), bearer(token)))
				.bodyJson().extractingPath("$.profilePictureUrl").isNull();
	}

	private MvcTestResult patch(String json) {
		return mvc.patch().uri("/api/v1/users/me").header(authorization(), bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content(json).exchange();
	}

	private MvcTestResult upload(byte[] content) {
		return mvc.put().uri("/api/v1/users/me/profile-picture").header(authorization(), bearer(token))
				.multipart().file(new MockMultipartFile("file", "photo.png", "image/png", content)).exchange();
	}

}
