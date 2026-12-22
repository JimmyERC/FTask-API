package com.jimmyerc.ftask.shared.presentation;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.shared.domain.exception.ConflictException;
import com.jimmyerc.ftask.shared.domain.exception.ResourceNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest(GlobalExceptionHandlerTest.ThrowingController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandlerTest.ThrowingController.class)
class GlobalExceptionHandlerTest {

	@Autowired
	MockMvcTester mvc;

	@Test
	void notFoundIsProblemJson404() {
		assertThat(mvc.get().uri("/test/not-found"))
				.hasStatus(HttpStatus.NOT_FOUND)
				.hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
				.bodyJson().extractingPath("$.detail").isEqualTo("Thing not found");
	}

	@Test
	void conflictIs409() {
		assertThat(mvc.get().uri("/test/conflict")).hasStatus(HttpStatus.CONFLICT);
	}

	@Test
	void unexpectedErrorIs500WithoutInternals() {
		assertThat(mvc.get().uri("/test/boom"))
				.hasStatus(HttpStatus.INTERNAL_SERVER_ERROR)
				.bodyJson().extractingPath("$.detail").isEqualTo("An unexpected error occurred");
		assertThat(mvc.get().uri("/test/boom")).bodyText().doesNotContain("SELECT");
	}

	@Test
	void validationErrorListsTheInvalidFields() {
		assertThat(mvc.post().uri("/test/validate").contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"\"}"))
				.hasStatus(HttpStatus.BAD_REQUEST)
				.bodyJson().extractingPath("$.errors[0].field").isEqualTo("name");
	}

	@Test
	void malformedJsonIs400() {
		assertThat(mvc.post().uri("/test/validate").contentType(MediaType.APPLICATION_JSON).content("{oops"))
				.hasStatus(HttpStatus.BAD_REQUEST);
	}

	@RestController
	static class ThrowingController {

		@GetMapping("/test/not-found")
		void notFound() {
			throw new ResourceNotFoundException("Thing not found");
		}

		@GetMapping("/test/conflict")
		void conflict() {
			throw new ConflictException("Duplicate");
		}

		@GetMapping("/test/boom")
		void boom() {
			throw new IllegalStateException("SELECT * FROM secrets failed");
		}

		@PostMapping("/test/validate")
		void validate(@Valid @RequestBody Payload payload) {
		}

		record Payload(@NotBlank String name) {
		}

	}

}
