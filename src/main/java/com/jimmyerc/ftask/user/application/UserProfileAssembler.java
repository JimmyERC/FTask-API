package com.jimmyerc.ftask.user.application;

import com.jimmyerc.ftask.user.domain.model.User;
import com.jimmyerc.ftask.user.domain.port.ProfilePictureStorage;
import org.springframework.stereotype.Component;

@Component
public class UserProfileAssembler {

	private final ProfilePictureStorage storage;

	public UserProfileAssembler(ProfilePictureStorage storage) {
		this.storage = storage;
	}

	public UserProfile toProfile(User user) {
		String pictureUrl = user.getProfilePicturePath() == null ? null : storage.publicUrl(user.getProfilePicturePath());
		return new UserProfile(user.getId(), user.getEmail(), user.getUsername(), pictureUrl, user.isEmailVerified(),
				user.getTimezone().getId(), user.getCreatedAt(), user.getUpdatedAt());
	}

}
