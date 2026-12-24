package com.jimmyerc.ftask.shared.infrastructure.security;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param allowedOrigins websites whose pages can call the API (env var {@code CORS_ALLOWED_ORIGINS}
 *                       in prod), such as {@code https://ftask.example.com}. Spring's origin patterns
 *                       are accepted too. Empty: CORS is off.
 */
@ConfigurationProperties("ftask.security.cors")
public record CorsProperties(List<String> allowedOrigins) {

	public CorsProperties {
		allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
	}

}
