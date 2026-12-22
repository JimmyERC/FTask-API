package com.jimmyerc.ftask.auth.application;

/**
 * @param expiresIn        access token lifetime in seconds
 * @param refreshExpiresIn refresh token lifetime in seconds
 */
public record AuthTokens(String accessToken, long expiresIn, String refreshToken, long refreshExpiresIn) {
}
