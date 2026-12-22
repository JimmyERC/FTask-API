package com.jimmyerc.ftask.user.presentation;

import com.jimmyerc.ftask.user.application.UserProfile;
import java.time.Instant;
import java.util.UUID;

public record UserResponse(
		UUID id,
		String email,
		String username,
		String profilePictureUrl,
		boolean emailVerified,
		String timezone,
		Instant createdAt,
		Instant updatedAt) {

	static UserResponse from(UserProfile profile) {
		return new UserResponse(profile.id(), profile.email(), profile.username(), profile.profilePictureUrl(),
				profile.emailVerified(), profile.timezone(), profile.createdAt(), profile.updatedAt());
	}

}
