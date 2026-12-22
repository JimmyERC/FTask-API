package com.jimmyerc.ftask.auth.domain.model;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;

/** A long-lived session. Only the SHA-256 of the token is stored. */
@Getter
public class RefreshToken {

	private final UUID id;
	private final UUID userId;
	private final String tokenHash;
	private final Instant expiresAt;
	private Instant revokedAt;
	private final Instant createdAt;

	private RefreshToken(UUID id, UUID userId, String tokenHash, Instant expiresAt, Instant revokedAt,
			Instant createdAt) {
		this.id = Objects.requireNonNull(id);
		this.userId = Objects.requireNonNull(userId);
		this.tokenHash = Objects.requireNonNull(tokenHash);
		this.expiresAt = Objects.requireNonNull(expiresAt);
		this.revokedAt = revokedAt;
		this.createdAt = Objects.requireNonNull(createdAt);
	}

	public static RefreshToken issue(UUID userId, String tokenHash, Instant now, Duration ttl) {
		return new RefreshToken(UUID.randomUUID(), userId, tokenHash, now.plus(ttl), null, now);
	}

	public static RefreshToken restore(UUID id, UUID userId, String tokenHash, Instant expiresAt,
			Instant revokedAt, Instant createdAt) {
		return new RefreshToken(id, userId, tokenHash, expiresAt, revokedAt, createdAt);
	}

	public boolean isRevoked() {
		return revokedAt != null;
	}

	public boolean isExpired(Instant now) {
		return !now.isBefore(expiresAt);
	}

	public void revoke(Instant now) {
		if (revokedAt == null) {
			revokedAt = now;
		}
	}

}
