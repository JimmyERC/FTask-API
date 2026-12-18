package com.jimmyerc.ftask.auth.presentation;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Request bodies of {@link AuthController}. */
final class AuthRequests {

	private AuthRequests() {
	}

	record EmailRequest(@NotBlank @Email String email) {
	}

	record CodeRequest(
			@NotBlank @Email String email,
			@NotBlank @Pattern(regexp = "\\d{6}", message = "must be a 6-digit code") String code) {
	}

	record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {
	}

	record RefreshTokenRequest(@NotBlank String refreshToken) {
	}

}
