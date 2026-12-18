package com.jimmyerc.ftask.auth.domain.port;

import java.time.Duration;
import java.util.UUID;

public interface AccessTokenIssuer {

	AccessToken issue(UUID userId, String email);

	record AccessToken(String value, Duration expiresIn) {
	}

}
