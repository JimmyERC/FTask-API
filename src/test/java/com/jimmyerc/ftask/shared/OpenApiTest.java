package com.jimmyerc.ftask.shared;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class OpenApiTest extends IntegrationTest {

	@Test
	void publishesTheSpecWithoutAToken() {
		assertThat(mvc.get().uri("/v3/api-docs")).hasStatus(HttpStatus.OK)
				.bodyJson().satisfies(body -> {
					assertThat(body).extractingPath("$.info.title").isEqualTo("FTask API");
					assertThat(body).extractingPath("$.components.securitySchemes.bearerAuth.scheme").isEqualTo("bearer");
					assertThat(body).hasPathSatisfying("$.paths['/api/v1/metrics/estimation']",
							value -> assertThat(value).isNotNull());
				});
	}

	@Test
	void authEndpointsArePublicAndTheRestNeedTheToken() {
		assertThat(mvc.get().uri("/v3/api-docs")).bodyJson().satisfies(body -> {
			assertThat(body).extractingPath("$.paths['/api/v1/auth/login'].post.security").asArray().isEmpty();
			assertThat(body).extractingPath("$.security[0].bearerAuth").isNotNull();
		});
	}

	@Test
	void theAuthenticatedUserIsNotARequestParameter() {
		assertThat(mvc.get().uri("/v3/api-docs")).bodyJson()
				.extractingPath("$.paths['/api/v1/projects'].get.parameters[*].name").asArray()
				.containsExactly("status");
	}

	@Test
	void servesSwaggerUi() {
		assertThat(mvc.get().uri("/swagger-ui/index.html")).hasStatus(HttpStatus.OK);
	}

}
