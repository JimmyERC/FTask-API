package com.jimmyerc.ftask.auth.application;

import com.jimmyerc.ftask.auth.domain.model.RefreshToken;
import com.jimmyerc.ftask.auth.domain.port.RefreshTokenRepository;
import com.jimmyerc.ftask.shared.domain.exception.UnauthorizedException;
import com.jimmyerc.ftask.user.domain.model.User;
import com.jimmyerc.ftask.user.domain.port.UserRepository;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Refresh (with rotation) and logout. */
@Service
public class SessionUseCase {

	private static final String INVALID_TOKEN = "Invalid or expired refresh token";

	private final RefreshTokenRepository refreshTokens;
	private final UserRepository users;
	private final AuthTokenService tokens;
	private final Clock clock;

	public SessionUseCase(RefreshTokenRepository refreshTokens, UserRepository users, AuthTokenService tokens,
			Clock clock) {
		this.refreshTokens = refreshTokens;
		this.users = users;
		this.tokens = tokens;
		this.clock = clock;
	}

	/**
	 * Every refresh token works once. Presenting one already used means it was
	 * stolen (or replayed), so every session of that user is closed.
	 */
	@Transactional(noRollbackFor = UnauthorizedException.class)
	public AuthTokens refresh(String rawRefreshToken) {
		Instant now = clock.instant();
		RefreshToken current = refreshTokens.findByTokenHash(AuthTokenService.hash(rawRefreshToken))
				.orElseThrow(() -> new UnauthorizedException(INVALID_TOKEN));
		if (current.isRevoked()) {
			refreshTokens.revokeAllForUser(current.getUserId(), now);
			throw new UnauthorizedException(INVALID_TOKEN);
		}
		if (current.isExpired(now)) {
			throw new UnauthorizedException(INVALID_TOKEN);
		}
		User user = users.findById(current.getUserId()).orElseThrow(() -> new UnauthorizedException(INVALID_TOKEN));
		current.revoke(now);
		refreshTokens.save(current);
		return tokens.issueFor(user);
	}

	/** Idempotent: an unknown or already revoked token is not an error. */
	@Transactional
	public void logout(String rawRefreshToken) {
		refreshTokens.findByTokenHash(AuthTokenService.hash(rawRefreshToken)).ifPresent(token -> {
			token.revoke(clock.instant());
			refreshTokens.save(token);
		});
	}

}
