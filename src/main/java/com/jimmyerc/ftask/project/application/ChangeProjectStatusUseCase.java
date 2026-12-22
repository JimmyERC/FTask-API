package com.jimmyerc.ftask.project.application;

import com.jimmyerc.ftask.project.domain.exception.ProjectNotFoundException;
import com.jimmyerc.ftask.project.domain.model.Project;
import com.jimmyerc.ftask.project.domain.port.ProjectProgress;
import com.jimmyerc.ftask.project.domain.port.ProjectRepository;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Manual completion and reopening of a project. */
@Service
public class ChangeProjectStatusUseCase {

	private final ProjectRepository projects;
	private final ProjectProgress progress;
	private final Clock clock;

	public ChangeProjectStatusUseCase(ProjectRepository projects, ProjectProgress progress, Clock clock) {
		this.projects = projects;
		this.progress = progress;
		this.clock = clock;
	}

	@Transactional
	public Project complete(UUID userId, UUID projectId) {
		Project project = find(userId, projectId);
		project.complete(clock.instant());
		return projects.save(project);
	}

	@Transactional
	public Project reopen(UUID userId, UUID projectId) {
		Project project = find(userId, projectId);
		project.reopen(progress.hasRegisteredPomodoros(projectId), clock.instant());
		return projects.save(project);
	}

	private Project find(UUID userId, UUID projectId) {
		return projects.findByIdAndUserId(projectId, userId).orElseThrow(ProjectNotFoundException::new);
	}

}
