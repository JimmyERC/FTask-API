package com.jimmyerc.ftask.user.application;

import java.time.Instant;
import java.util.UUID;

public record UserProfile(
		UUID id,
		String email,
		String username,
		String profilePictureUrl,
		boolean emailVerified,
		String timezone,
		Instant createdAt,
		Instant updatedAt) {
}
