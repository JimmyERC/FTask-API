package com.jimmyerc.ftask.user.presentation;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Every field is optional; the ones left out do not change. */
public record UpdateProfileRequest(
		@Size(min = 3, max = 30) @Pattern(regexp = ".*\\S.*", message = "must not be blank") String username,
		@Size(min = 1, max = 64) String timezone) {
}
