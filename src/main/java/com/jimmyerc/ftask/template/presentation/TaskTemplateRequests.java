package com.jimmyerc.ftask.template.presentation;

import com.jimmyerc.ftask.task.domain.model.TaskDraft;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

final class TaskTemplateRequests {

	private static final int NAME_MAX = 100;
	private static final int TASKS_MAX = 100;

	private TaskTemplateRequests() {
	}

	record CreateTemplateRequest(
			@NotBlank @Size(max = NAME_MAX) String name,
			@NotEmpty @Size(max = TASKS_MAX) List<@NotNull @Valid TemplateTaskRequest> tasks) {
	}

	/** Every field is optional; {@code tasks} replaces the whole list. */
	record UpdateTemplateRequest(
			@Size(min = 1, max = NAME_MAX) @Pattern(regexp = ".*\\S.*", message = "must not be blank") String name,
			@Size(min = 1, max = TASKS_MAX) List<@NotNull @Valid TemplateTaskRequest> tasks) {
	}

	/** Same limits as a task; {@code estimatedPomodoros} defaults to 1. */
	record TemplateTaskRequest(
			@NotBlank @Size(max = 200) String name,
			@Size(max = 2000) String description,
			@Min(1) @Max(100) Integer estimatedPomodoros) {
	}

	/** Without {@code projectId}, the tasks have no project. */
	record ApplyTemplateRequest(UUID projectId) {
	}

	/** @param tasks null when they do not change */
	static List<TaskDraft> drafts(List<TemplateTaskRequest> tasks) {
		return tasks == null ? null : tasks.stream().map(task -> new TaskDraft(task.name(), task.description(),
				task.estimatedPomodoros() == null ? 1 : task.estimatedPomodoros())).toList();
	}

}
