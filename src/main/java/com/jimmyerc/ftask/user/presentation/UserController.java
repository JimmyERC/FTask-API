package com.jimmyerc.ftask.user.presentation;

import com.jimmyerc.ftask.shared.presentation.CurrentUserId;
import com.jimmyerc.ftask.user.application.ChangePasswordUseCase;
import com.jimmyerc.ftask.user.application.GetCurrentUserUseCase;
import com.jimmyerc.ftask.user.application.ProfilePictureUseCase;
import com.jimmyerc.ftask.user.application.UpdateProfileUseCase;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/users/me")
class UserController {

	private final GetCurrentUserUseCase getCurrentUser;
	private final UpdateProfileUseCase updateProfile;
	private final ChangePasswordUseCase changePassword;
	private final ProfilePictureUseCase profilePicture;

	UserController(GetCurrentUserUseCase getCurrentUser, UpdateProfileUseCase updateProfile,
			ChangePasswordUseCase changePassword, ProfilePictureUseCase profilePicture) {
		this.getCurrentUser = getCurrentUser;
		this.updateProfile = updateProfile;
		this.changePassword = changePassword;
		this.profilePicture = profilePicture;
	}

	@GetMapping
	UserResponse me(@CurrentUserId UUID userId) {
		return UserResponse.from(getCurrentUser.get(userId));
	}

	@PatchMapping
	UserResponse update(@CurrentUserId UUID userId, @Valid @RequestBody UpdateProfileRequest request) {
		return UserResponse.from(updateProfile.update(
				new UpdateProfileUseCase.Command(userId, request.username(), request.timezone())));
	}

	@PutMapping("/password")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void changePassword(@CurrentUserId UUID userId, @Valid @RequestBody ChangePasswordRequest request) {
		changePassword.change(
				new ChangePasswordUseCase.Command(userId, request.currentPassword(), request.newPassword()));
	}

	@PutMapping(path = "/profile-picture", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	UserResponse uploadProfilePicture(@CurrentUserId UUID userId, @RequestPart("file") MultipartFile file)
			throws IOException {
		return UserResponse.from(profilePicture.replace(userId, file.getBytes()));
	}

	@DeleteMapping("/profile-picture")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void removeProfilePicture(@CurrentUserId UUID userId) {
		profilePicture.remove(userId);
	}

}
