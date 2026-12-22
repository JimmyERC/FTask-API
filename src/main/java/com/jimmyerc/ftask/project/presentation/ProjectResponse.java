package com.jimmyerc.ftask.project.presentation;

import com.jimmyerc.ftask.project.domain.model.Project;
import com.jimmyerc.ftask.project.domain.model.ProjectStatus;
import java.time.Instant;
import java.util.UUID;

public record ProjectResponse(
		UUID id,
		String name,
		String description,
		ProjectStatus status,
		Instant createdAt,
		Instant updatedAt,
		Instant completedAt) {

	static ProjectResponse from(Project project) {
		return new ProjectResponse(project.getId(), project.getName(), project.getDescription(), project.getStatus(),
				project.getCreatedAt(), project.getUpdatedAt(), project.getCompletedAt());
	}

}
