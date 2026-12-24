package com.jimmyerc.ftask.task.presentation;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

final class TaskRequests {

	static final int NAME_MAX = 200;
	static final int DESCRIPTION_MAX = 2000;
	static final int ESTIMATE_MAX = 100;

	private TaskRequests() {
	}

	/** {@code estimatedPomodoros} defaults to 1. */
	record CreateTaskRequest(
			@NotBlank @Size(max = NAME_MAX) String name,
			@Size(max = DESCRIPTION_MAX) String description,
			@Min(1) @Max(ESTIMATE_MAX) Integer estimatedPomodoros) {
	}

	/** Every field is optional; an empty description removes it. {@code position} starts at 0. */
	record UpdateTaskRequest(
			@Size(min = 1, max = NAME_MAX) @Pattern(regexp = ".*\\S.*", message = "must not be blank") String name,
			@Size(max = DESCRIPTION_MAX) String description,
			@Min(1) @Max(ESTIMATE_MAX) Integer estimatedPomodoros,
			@PositiveOrZero Integer position) {
	}

}
