package com.jimmyerc.ftask.shared.infrastructure.openapi;

import com.jimmyerc.ftask.shared.presentation.CurrentUserId;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.List;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger UI at {@code /swagger-ui.html}, spec at {@code /v3/api-docs}. Every endpoint needs the
 * access token except {@code /api/v1/auth/**}: paste it once with the "Authorize" button.
 */
@Configuration
class OpenApiConfig {

	static final String BEARER = "bearerAuth";

	static {
		// The authenticated user comes from the token, not from the request.
		SpringDocUtils.getConfig().addAnnotationsToIgnore(CurrentUserId.class);
	}

	@Bean
	OpenAPI ftaskOpenApi() {
		return new OpenAPI()
				.info(new Info()
						.title("FTask API")
						.version("v1")
						.description("Projects, tasks and Pomodoro sessions. Errors use RFC 9457 Problem Details."))
				.components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
						.type(SecurityScheme.Type.HTTP)
						.scheme("bearer")
						.bearerFormat("JWT")
						.description("Access token from POST /api/v1/auth/login (valid for 1 hour).")))
				.addSecurityItem(new SecurityRequirement().addList(BEARER));
	}

	/** The auth endpoints are public: no padlock on them. */
	@Bean
	OpenApiCustomizer publicAuthEndpoints() {
		return openApi -> openApi.getPaths().forEach((path, item) -> {
			if (path.startsWith("/api/v1/auth/")) {
				item.readOperations().forEach(operation -> operation.setSecurity(List.of()));
			}
		});
	}

}
