package com.jimmyerc.ftask.task.presentation;

import com.jimmyerc.ftask.task.application.CreateWorkFromItemUseCase.NewTask;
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

/** Bodies to convert an item of the week or of a year. {@code name} defaults to the title of the item. */
public final class ConversionRequests {

	private static final int PROJECT_NAME_MAX = 100;
	private static final int TASKS_MAX = 100;
	private static final String NOT_BLANK = ".*\\S.*";
	private static final String NOT_BLANK_MESSAGE = "must not be blank";

	private ConversionRequests() {
	}

	/** Without {@code projectId}, the task has no project. */
	public record ConvertToTaskRequest(
			UUID projectId,
			@Size(min = 1, max = TaskRequests.NAME_MAX) @Pattern(regexp = NOT_BLANK, message = NOT_BLANK_MESSAGE)
			String name,
			@NotNull @Min(1) @Max(TaskRequests.ESTIMATE_MAX) Integer estimatedPomodoros) {

		public NewTask task() {
			return new NewTask(name, estimatedPomodoros);
		}

	}

	/** The estimate of the project is the sum of its tasks, so it needs at least one. */
	public record ConvertToProjectRequest(
			@Size(min = 1, max = PROJECT_NAME_MAX) @Pattern(regexp = NOT_BLANK, message = NOT_BLANK_MESSAGE)
			String name,
			@NotEmpty @Size(max = TASKS_MAX) List<@NotNull @Valid FirstTaskRequest> tasks) {

		public List<NewTask> firstTasks() {
			return tasks.stream().map(task -> new NewTask(task.name(), task.estimatedPomodoros())).toList();
		}

	}

	public record FirstTaskRequest(
			@NotBlank @Size(max = TaskRequests.NAME_MAX) String name,
			@NotNull @Min(1) @Max(TaskRequests.ESTIMATE_MAX) Integer estimatedPomodoros) {
	}

}
