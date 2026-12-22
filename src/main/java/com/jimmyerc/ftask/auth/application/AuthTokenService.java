package com.jimmyerc.ftask.auth.application;

import com.jimmyerc.ftask.auth.domain.model.RefreshToken;
import com.jimmyerc.ftask.auth.domain.port.AccessTokenIssuer;
import com.jimmyerc.ftask.auth.domain.port.AccessTokenIssuer.AccessToken;
import com.jimmyerc.ftask.auth.domain.port.RefreshTokenRepository;
import com.jimmyerc.ftask.user.domain.model.User;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.stereotype.Component;

/** Opens a session: a short-lived JWT plus an opaque refresh token. */
@Component
public class AuthTokenService {

	private final AccessTokenIssuer accessTokenIssuer;
	private final RefreshTokenRepository refreshTokens;
	private final TokenProperties properties;
	private final Clock clock;
	private final SecureRandom random = new SecureRandom();

	public AuthTokenService(AccessTokenIssuer accessTokenIssuer, RefreshTokenRepository refreshTokens,
			TokenProperties properties, Clock clock) {
		this.accessTokenIssuer = accessTokenIssuer;
		this.refreshTokens = refreshTokens;
		this.properties = properties;
		this.clock = clock;
	}

	public AuthTokens issueFor(User user) {
		AccessToken accessToken = accessTokenIssuer.issue(user.getId(), user.getEmail());
		String refreshToken = newRefreshToken();
		refreshTokens.save(RefreshToken.issue(user.getId(), hash(refreshToken), clock.instant(),
				properties.refreshTokenTtl()));
		return new AuthTokens(accessToken.value(), accessToken.expiresIn().toSeconds(), refreshToken,
				properties.refreshTokenTtl().toSeconds());
	}

	/** SHA-256 is enough here: the token is 256 random bits, nothing to brute-force. */
	public static String hash(String refreshToken) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256")
					.digest(refreshToken.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		} catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-256 not available", ex);
		}
	}

	private String newRefreshToken() {
		byte[] bytes = new byte[32];
		random.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

}
