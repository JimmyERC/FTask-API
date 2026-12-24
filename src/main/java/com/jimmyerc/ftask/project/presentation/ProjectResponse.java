package com.jimmyerc.ftask.project.presentation;

import com.jimmyerc.ftask.project.domain.model.Project;
import com.jimmyerc.ftask.project.domain.model.ProjectPomodoros;
import com.jimmyerc.ftask.project.domain.model.ProjectStatus;
import java.time.Instant;
import java.util.UUID;

/** The Pomodoros are the sum of its tasks. */
public record ProjectResponse(
		UUID id,
		String name,
		String description,
		ProjectStatus status,
		int estimatedPomodoros,
		int completedPomodoros,
		Instant createdAt,
		Instant updatedAt,
		Instant completedAt) {

	static ProjectResponse from(Project project, ProjectPomodoros pomodoros) {
		return new ProjectResponse(project.getId(), project.getName(), project.getDescription(), project.getStatus(),
				pomodoros.estimated(), pomodoros.completed(), project.getCreatedAt(), project.getUpdatedAt(), project.getCompletedAt());
	}

}
