package com.jimmyerc.ftask.user.presentation;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * @param timezone IANA zone of the device (the frontend sends it automatically); optional
 */
public record RegisterRequest(
		@NotBlank @Email @Size(max = 254) String email,
		@NotBlank @Size(min = 3, max = 30) String username,
		@NotBlank @Size(min = PasswordRules.MIN_LENGTH, max = PasswordRules.MAX_LENGTH,
				message = PasswordRules.MESSAGE) String password,
		@Size(max = 64) String timezone) {
}
