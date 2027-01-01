package com.jimmyerc.ftask.task.application;

import com.jimmyerc.ftask.project.application.ChangeProjectStatusUseCase;
import com.jimmyerc.ftask.project.domain.exception.ProjectNotFoundException;
import com.jimmyerc.ftask.project.domain.port.ProjectRepository;
import com.jimmyerc.ftask.task.domain.exception.TaskNotFoundException;
import com.jimmyerc.ftask.task.domain.model.Task;
import com.jimmyerc.ftask.task.domain.model.TaskDraft;
import com.jimmyerc.ftask.task.domain.model.TaskStatus;
import com.jimmyerc.ftask.task.domain.port.TaskRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Create, read, update and delete tasks. A task may belong to a project of the same user. */
@Service
public class ManageTasksUseCase {

	private final TaskRepository tasks;
	private final ProjectRepository projects;
	private final ChangeProjectStatusUseCase projectStatus;
	private final Clock clock;

	public ManageTasksUseCase(TaskRepository tasks, ProjectRepository projects,
			ChangeProjectStatusUseCase projectStatus, Clock clock) {
		this.tasks = tasks;
		this.projects = projects;
		this.projectStatus = projectStatus;
		this.clock = clock;
	}

	/** @see #createAll */
	@Transactional
	public Task create(UUID userId, UUID projectId, String name, String description, int estimatedPomodoros) {
		return createAll(userId, projectId, List.of(new TaskDraft(name, description, estimatedPomodoros))).getFirst();
	}

	/**
	 * The new tasks go last. Adding them to a completed project reopens it (and restores its tasks).
	 *
	 * @param projectId null for tasks without a project
	 */
	@Transactional
	public List<Task> createAll(UUID userId, UUID projectId, List<TaskDraft> drafts) {
		if (projectId != null) {
			projectStatus.reopenIfCompleted(userId, projectId);
		}
		int position = siblings(userId, projectId).stream().mapToInt(task -> task.getPosition() + 1).max().orElse(0);
		List<Task> created = new ArrayList<>();
		for (TaskDraft draft : drafts) {
			created.add(Task.create(projectId, userId, draft.name(), draft.description(), draft.estimatedPomodoros(),
					position++, clock.instant()));
		}
		tasks.saveAll(created);
		return created;
	}

	@Transactional(readOnly = true)
	public List<Task> listByProject(UUID userId, UUID projectId, TaskStatus status) {
		requireProject(userId, projectId);
		return tasks.findAllByProjectId(projectId, status);
	}

	@Transactional(readOnly = true)
	public List<Task> listWithoutProject(UUID userId, TaskStatus status) {
		return tasks.findAllWithoutProject(userId, status);
	}

	@Transactional(readOnly = true)
	public List<Task> listAll(UUID userId, TaskStatus status, boolean includeCleared) {
		return tasks.findAllByUserId(userId, status, includeCleared);
	}

	@Transactional(readOnly = true)
	public Task get(UUID userId, UUID taskId) {
		return find(userId, taskId);
	}

	/** Partial update: null fields do not change. The position counts every task of the project, completed or not. */
	@Transactional
	public Task update(UUID userId, UUID taskId, String name, String description, Integer estimatedPomodoros,
			Integer position) {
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
		if (position != null) {
			move(task, position);
		}
		return tasks.save(task);
	}

	@Transactional
	public void delete(UUID userId, UUID taskId) {
		Task task = find(userId, taskId);
		task.delete(clock.instant());
		tasks.save(task);
	}

	/**
	 * Takes the completed tasks out of the lists. They are not deleted, so the metrics and the
	 * Pomodoros of the project stay the same.
	 *
	 * @param projectId null for the tasks without a project
	 */
	@Transactional
	public void clearCompleted(UUID userId, UUID projectId) {
		if (projectId == null) {
			tasks.clearCompletedWithoutProject(userId, clock.instant());
			return;
		}
		requireProject(userId, projectId);
		tasks.clearCompletedByProjectId(projectId, clock.instant());
	}

	/** Renumbers the tasks of the project; a position past the end means last. */
	private void move(Task task, int position) {
		List<Task> ordered = new ArrayList<>(siblings(task.getUserId(), task.getProjectId()).stream()
				.filter(other -> !other.getId().equals(task.getId()))
				.toList());
		ordered.add(Math.min(position, ordered.size()), task);
		for (int i = 0; i < ordered.size(); i++) {
			ordered.get(i).moveTo(i);
		}
		tasks.saveAll(ordered);
	}

	private List<Task> siblings(UUID userId, UUID projectId) {
		return projectId == null ? tasks.findAllWithoutProject(userId, null) : tasks.findAllByProjectId(projectId, null);
	}

	private Task find(UUID userId, UUID taskId) {
		return tasks.findByIdAndUserId(taskId, userId).orElseThrow(TaskNotFoundException::new);
	}

	private void requireProject(UUID userId, UUID projectId) {
		if (projects.findByIdAndUserId(projectId, userId).isEmpty()) {
			throw new ProjectNotFoundException();
		}
	}

}
