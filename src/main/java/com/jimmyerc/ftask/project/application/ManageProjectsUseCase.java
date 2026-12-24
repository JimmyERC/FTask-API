package com.jimmyerc.ftask.project.application;

import com.jimmyerc.ftask.project.domain.event.ProjectDeletedEvent;
import com.jimmyerc.ftask.project.domain.exception.ProjectNotFoundException;
import com.jimmyerc.ftask.project.domain.model.Project;
import com.jimmyerc.ftask.project.domain.model.ProjectPomodoros;
import com.jimmyerc.ftask.project.domain.model.ProjectStatus;
import com.jimmyerc.ftask.project.domain.port.ProjectProgress;
import com.jimmyerc.ftask.project.domain.port.ProjectRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Create, read, update and delete the projects of one user. Deleting one also hides its tasks. */
@Service
public class ManageProjectsUseCase {

	private final ProjectRepository projects;
	private final ProjectProgress progress;
	private final ApplicationEventPublisher events;
	private final Clock clock;

	public ManageProjectsUseCase(ProjectRepository projects, ProjectProgress progress,
			ApplicationEventPublisher events, Clock clock) {
		this.projects = projects;
		this.progress = progress;
		this.events = events;
		this.clock = clock;
	}

	@Transactional
	public Project create(UUID userId, String name, String description) {
		return projects.save(Project.create(userId, name, description, clock.instant()));
	}

	@Transactional(readOnly = true)
	public List<Project> list(UUID userId, ProjectStatus status) {
		return projects.findAllByUserId(userId, status);
	}

	@Transactional(readOnly = true)
	public Project get(UUID userId, UUID projectId) {
		return find(userId, projectId);
	}

	/** Projects without tasks are left out. */
	@Transactional(readOnly = true)
	public Map<UUID, ProjectPomodoros> pomodorosOf(Collection<UUID> projectIds) {
		return progress.pomodorosOf(projectIds);
	}

	/** Partial update: null fields do not change. */
	@Transactional
	public Project update(UUID userId, UUID projectId, String name, String description) {
		Project project = find(userId, projectId);
		Instant now = clock.instant();
		if (name != null) {
			project.rename(name, now);
		}
		if (description != null) {
			project.describe(description, now);
		}
		return projects.save(project);
	}

	@Transactional
	public void delete(UUID userId, UUID projectId) {
		Project project = find(userId, projectId);
		project.delete(clock.instant());
		projects.save(project);
		events.publishEvent(new ProjectDeletedEvent(projectId));
	}

	private Project find(UUID userId, UUID projectId) {
		return projects.findByIdAndUserId(projectId, userId).orElseThrow(ProjectNotFoundException::new);
	}

}
