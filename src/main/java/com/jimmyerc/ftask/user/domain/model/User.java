package com.jimmyerc.ftask.user.domain.model;

import com.jimmyerc.ftask.shared.domain.exception.ConflictException;
import com.jimmyerc.ftask.shared.domain.exception.InvalidRequestException;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;

@Getter
public class User {

	public static final ZoneId DEFAULT_TIMEZONE = ZoneId.of("America/El_Salvador");

	private final UUID id;
	private final String email;
	private String username;
	private String passwordHash;
	private String profilePicturePath;
	private boolean emailVerified;
	private ZoneId timezone;
	private final Instant createdAt;
	private Instant updatedAt;

	private User(UUID id, String email, String username, String passwordHash, String profilePicturePath,
			boolean emailVerified, ZoneId timezone, Instant createdAt, Instant updatedAt) {
		this.id = Objects.requireNonNull(id);
		this.email = Objects.requireNonNull(email);
		this.username = Objects.requireNonNull(username);
		this.passwordHash = Objects.requireNonNull(passwordHash);
		this.profilePicturePath = profilePicturePath;
		this.emailVerified = emailVerified;
		this.timezone = Objects.requireNonNull(timezone);
		this.createdAt = Objects.requireNonNull(createdAt);
		this.updatedAt = Objects.requireNonNull(updatedAt);
	}

	/** A new account starts with its email not verified. */
	public static User register(String email, String username, String passwordHash, ZoneId timezone, Instant now) {
		return new User(UUID.randomUUID(), normalizeEmail(email), username.trim(), passwordHash, null, false,
				timezone, now, now);
	}

	/** Rebuilds a user already stored; no rule is applied. */
	public static User restore(UUID id, String email, String username, String passwordHash,
			String profilePicturePath, boolean emailVerified, ZoneId timezone, Instant createdAt, Instant updatedAt) {
		return new User(id, email, username, passwordHash, profilePicturePath, emailVerified, timezone, createdAt,
				updatedAt);
	}

	public static String normalizeEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}

	/** Parses an IANA zone such as {@code America/El_Salvador}; blank means the default zone. */
	public static ZoneId parseTimezone(String timezone) {
		if (timezone == null || timezone.isBlank()) {
			return DEFAULT_TIMEZONE;
		}
		try {
			return ZoneId.of(timezone.trim());
		} catch (DateTimeException ex) {
			throw new InvalidRequestException("Invalid timezone: " + timezone);
		}
	}

	public void verifyEmail(Instant now) {
		if (emailVerified) {
			throw new ConflictException("The email is already verified");
		}
		emailVerified = true;
		updatedAt = now;
	}

	public void rename(String username, Instant now) {
		this.username = username.trim();
		updatedAt = now;
	}

	public void changeTimezone(ZoneId timezone, Instant now) {
		this.timezone = Objects.requireNonNull(timezone);
		updatedAt = now;
	}

	public void changePasswordHash(String passwordHash, Instant now) {
		this.passwordHash = Objects.requireNonNull(passwordHash);
		updatedAt = now;
	}

	public void changeProfilePicture(String profilePicturePath, Instant now) {
		this.profilePicturePath = profilePicturePath;
		updatedAt = now;
	}

}
