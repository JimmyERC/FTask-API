package com.jimmyerc.ftask.auth.domain.model;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;

/** A one-time code. Only its hash is stored. */
@Getter
public class OtpCode {

	private final UUID id;
	private final UUID userId;
	private final OtpPurpose purpose;
	private final String codeHash;
	private final Instant expiresAt;
	private int attempts;
	private boolean used;
	private final Instant createdAt;

	private OtpCode(UUID id, UUID userId, OtpPurpose purpose, String codeHash, Instant expiresAt, int attempts,
			boolean used, Instant createdAt) {
		this.id = Objects.requireNonNull(id);
		this.userId = Objects.requireNonNull(userId);
		this.purpose = Objects.requireNonNull(purpose);
		this.codeHash = Objects.requireNonNull(codeHash);
		this.expiresAt = Objects.requireNonNull(expiresAt);
		this.attempts = attempts;
		this.used = used;
		this.createdAt = Objects.requireNonNull(createdAt);
	}

	public static OtpCode issue(UUID userId, OtpPurpose purpose, String codeHash, Instant now, Duration ttl) {
		return new OtpCode(UUID.randomUUID(), userId, purpose, codeHash, now.plus(ttl), 0, false, now);
	}

	public static OtpCode restore(UUID id, UUID userId, OtpPurpose purpose, String codeHash, Instant expiresAt,
			int attempts, boolean used, Instant createdAt) {
		return new OtpCode(id, userId, purpose, codeHash, expiresAt, attempts, used, createdAt);
	}

	public boolean isUsable(Instant now, int maxAttempts) {
		return !used && now.isBefore(expiresAt) && attempts < maxAttempts;
	}

	/** Counts a wrong guess; the code dies after {@code maxAttempts} of them (brute-force guard). */
	public void registerFailedAttempt() {
		attempts++;
	}

	public void markUsed() {
		used = true;
	}

}
