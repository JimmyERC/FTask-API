package com.jimmyerc.ftask.task.presentation;

import com.jimmyerc.ftask.task.domain.model.Task;
import com.jimmyerc.ftask.task.domain.model.TaskStatus;
import java.time.Instant;
import java.util.UUID;

/** {@code projectId} is null when the task has no project. */
public record TaskResponse(
		UUID id,
		UUID projectId,
		String name,
		String description,
		int estimatedPomodoros,
		int completedPomodoros,
		TaskStatus status,
		int position,
		Instant createdAt,
		Instant updatedAt,
		Instant completedAt) {

	public static TaskResponse from(Task task) {
		return new TaskResponse(task.getId(), task.getProjectId(), task.getName(), task.getDescription(),
				task.getEstimatedPomodoros(), task.getCompletedPomodoros(), task.getStatus(), task.getPosition(),
				task.getCreatedAt(), task.getUpdatedAt(), task.getCompletedAt());
	}

}
