package com.jimmyerc.ftask.auth.presentation;

import com.jimmyerc.ftask.auth.application.AuthTokens;

/**
 * @param expiresIn        seconds until the access token expires
 * @param refreshExpiresIn seconds until the refresh token expires
 */
public record TokenResponse(String accessToken, String tokenType, long expiresIn, String refreshToken,
		long refreshExpiresIn) {

	static TokenResponse from(AuthTokens tokens) {
		return new TokenResponse(tokens.accessToken(), "Bearer", tokens.expiresIn(), tokens.refreshToken(),
				tokens.refreshExpiresIn());
	}

}
