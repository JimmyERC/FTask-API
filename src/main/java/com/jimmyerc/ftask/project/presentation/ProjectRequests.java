package com.jimmyerc.ftask.project.presentation;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

final class ProjectRequests {

	static final int NAME_MAX = 100;
	static final int DESCRIPTION_MAX = 1000;

	private ProjectRequests() {
	}

	record CreateProjectRequest(
			@NotBlank @Size(max = NAME_MAX) String name,
			@Size(max = DESCRIPTION_MAX) String description) {
	}

	/** Every field is optional; an empty description removes it. */
	record UpdateProjectRequest(
			@Size(min = 1, max = NAME_MAX) @Pattern(regexp = ".*\\S.*", message = "must not be blank") String name,
			@Size(max = DESCRIPTION_MAX) String description) {
	}

}
