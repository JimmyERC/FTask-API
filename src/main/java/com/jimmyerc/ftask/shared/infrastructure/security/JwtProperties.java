package com.jimmyerc.ftask.shared.infrastructure.security;

import java.nio.charset.StandardCharsets;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param secret HMAC-SHA256 key (env var {@code JWT_SECRET}), at least 32 bytes
 * @param issuer value of the {@code iss} claim, checked on every request
 */
@ConfigurationProperties("ftask.security.jwt")
public record JwtProperties(String secret, String issuer) {

	public JwtProperties {
		if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
			throw new IllegalArgumentException("ftask.security.jwt.secret (JWT_SECRET) must be at least 32 bytes long");
		}
	}

}
