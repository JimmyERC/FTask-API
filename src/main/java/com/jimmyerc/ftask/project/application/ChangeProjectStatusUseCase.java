package com.jimmyerc.ftask.project.application;

import com.jimmyerc.ftask.project.domain.event.ProjectCompletedEvent;
import com.jimmyerc.ftask.project.domain.event.ProjectReopenedEvent;
import com.jimmyerc.ftask.project.domain.exception.ProjectNotFoundException;
import com.jimmyerc.ftask.project.domain.model.Project;
import com.jimmyerc.ftask.project.domain.model.ProjectStatus;
import com.jimmyerc.ftask.project.domain.port.ProjectProgress;
import com.jimmyerc.ftask.project.domain.port.ProjectRepository;
import java.time.Clock;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Every change of a project's status. Completing and reopening publish events so the
 * task module can complete or restore the project's tasks in the same transaction.
 */
@Service
public class ChangeProjectStatusUseCase {

	private final ProjectRepository projects;
	private final ProjectProgress progress;
	private final ApplicationEventPublisher events;
	private final Clock clock;

	public ChangeProjectStatusUseCase(ProjectRepository projects, ProjectProgress progress,
			ApplicationEventPublisher events, Clock clock) {
		this.projects = projects;
		this.progress = progress;
		this.events = events;
		this.clock = clock;
	}

	/** Completes the project and all its tasks. */
	@Transactional
	public Project complete(UUID userId, UUID projectId) {
		Project project = find(userId, projectId);
		project.complete(clock.instant());
		projects.save(project);
		events.publishEvent(new ProjectCompletedEvent(projectId, userId));
		return project;
	}

	/** Reopens the project and puts its tasks back as they were. */
	@Transactional
	public Project reopen(UUID userId, UUID projectId) {
		return reopen(find(userId, projectId));
	}

	/** Used by the task module when a task is added to, or reopened in, a completed project. */
	@Transactional
	public void reopenIfCompleted(UUID userId, UUID projectId) {
		Project project = find(userId, projectId);
		if (project.getStatus() == ProjectStatus.COMPLETED) {
			reopen(project);
		}
	}

	/** Used by the task module when one of its tasks becomes {@code IN_PROGRESS}. */
	@Transactional
	public void taskStarted(UUID userId, UUID projectId) {
		Project project = find(userId, projectId);
		if (project.getStatus() == ProjectStatus.COMPLETED) {
			reopen(project);
			return;
		}
		project.startProgress(clock.instant());
		projects.save(project);
	}

	private Project reopen(Project project) {
		project.reopen(progress.hasRegisteredPomodoros(project.getId()), clock.instant());
		projects.save(project);
		events.publishEvent(new ProjectReopenedEvent(project.getId(), project.getUserId()));
		return project;
	}

	private Project find(UUID userId, UUID projectId) {
		return projects.findByIdAndUserId(projectId, userId).orElseThrow(ProjectNotFoundException::new);
	}

}
