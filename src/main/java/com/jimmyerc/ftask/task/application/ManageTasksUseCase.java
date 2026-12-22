package com.jimmyerc.ftask.task.application;

import com.jimmyerc.ftask.project.domain.exception.ProjectNotFoundException;
import com.jimmyerc.ftask.project.domain.model.Project;
import com.jimmyerc.ftask.project.domain.model.ProjectStatus;
import com.jimmyerc.ftask.project.domain.port.ProjectRepository;
import com.jimmyerc.ftask.task.domain.exception.TaskNotFoundException;
import com.jimmyerc.ftask.task.domain.model.Task;
import com.jimmyerc.ftask.task.domain.model.TaskStatus;
import com.jimmyerc.ftask.task.domain.port.TaskRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Create, read, update and delete tasks. A task always belongs to a project of the same user. */
@Service
public class ManageTasksUseCase {

	private final TaskRepository tasks;
	private final ProjectRepository projects;
	private final Clock clock;

	public ManageTasksUseCase(TaskRepository tasks, ProjectRepository projects, Clock clock) {
		this.tasks = tasks;
		this.projects = projects;
		this.clock = clock;
	}

	/** Adding a task to a completed project reopens the project. */
	@Transactional
	public Task create(UUID userId, UUID projectId, String name, String description, int estimatedPomodoros) {
		Project project = findProject(userId, projectId);
		Instant now = clock.instant();
		if (project.getStatus() == ProjectStatus.COMPLETED) {
			project.reopen(tasks.anyWithPomodoros(projectId), now);
			projects.save(project);
		}
		return tasks.save(Task.create(projectId, userId, name, description, estimatedPomodoros, now));
	}

	@Transactional(readOnly = true)
	public List<Task> listByProject(UUID userId, UUID projectId, TaskStatus status) {
		findProject(userId, projectId);
		return tasks.findAllByProjectId(projectId, status);
	}

	@Transactional(readOnly = true)
	public List<Task> listAll(UUID userId, TaskStatus status) {
		return tasks.findAllByUserId(userId, status);
	}

	@Transactional(readOnly = true)
	public Task get(UUID userId, UUID taskId) {
		return find(userId, taskId);
	}

	/** Partial update: null fields do not change. */
	@Transactional
	public Task update(UUID userId, UUID taskId, String name, String description, Integer estimatedPomodoros) {
		Task task = find(userId, taskId);
		Instant now = clock.instant();
		if (name != null) {
			task.rename(name, now);
		}
		if (description != null) {
			task.describe(description, now);
		}
		if (estimatedPomodoros != null) {
			task.estimate(estimatedPomodoros, now);
		}
		return tasks.save(task);
	}

	@Transactional
	public void delete(UUID userId, UUID taskId) {
		Task task = find(userId, taskId);
		task.delete(clock.instant());
		tasks.save(task);
	}

	private Task find(UUID userId, UUID taskId) {
		return tasks.findByIdAndUserId(taskId, userId).orElseThrow(TaskNotFoundException::new);
	}

	private Project findProject(UUID userId, UUID projectId) {
		return projects.findByIdAndUserId(projectId, userId).orElseThrow(ProjectNotFoundException::new);
	}

}
