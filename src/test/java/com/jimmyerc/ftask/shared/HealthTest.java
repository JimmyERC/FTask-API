package com.jimmyerc.ftask.shared;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class HealthTest extends IntegrationTest {

	@Test
	void healthIsPublicAndHidesDetails() {
		assertThat(mvc.get().uri("/actuator/health")).hasStatus(HttpStatus.OK)
				.bodyJson().satisfies(body -> {
					assertThat(body).extractingPath("$.status").isEqualTo("UP");
					assertThat(body).doesNotHavePath("$.components");
				});
	}

	@Test
	void otherActuatorEndpointsAreNotExposed() {
		assertThat(mvc.get().uri("/actuator/env")).hasStatus4xxClientError();
		assertThat(mvc.get().uri("/actuator/beans")).hasStatus4xxClientError();
	}

}
