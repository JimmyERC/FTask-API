package com.jimmyerc.ftask.task.application;

import com.jimmyerc.ftask.project.application.ChangeProjectStatusUseCase;
import com.jimmyerc.ftask.task.domain.event.TaskCompletionChangedEvent;
import com.jimmyerc.ftask.task.domain.exception.TaskNotFoundException;
import com.jimmyerc.ftask.task.domain.model.Task;
import com.jimmyerc.ftask.task.domain.model.TaskStatus;
import com.jimmyerc.ftask.task.domain.port.TaskRepository;
import java.time.Clock;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Manual completion and reopening of a task. */
@Service
public class ChangeTaskStatusUseCase {

	private final TaskRepository tasks;
	private final ChangeProjectStatusUseCase projectStatus;
	private final ApplicationEventPublisher events;
	private final Clock clock;

	public ChangeTaskStatusUseCase(TaskRepository tasks, ChangeProjectStatusUseCase projectStatus,
			ApplicationEventPublisher events, Clock clock) {
		this.tasks = tasks;
		this.projectStatus = projectStatus;
		this.events = events;
		this.clock = clock;
	}

	@Transactional
	public Task complete(UUID userId, UUID taskId) {
		Task task = find(userId, taskId);
		task.complete(clock.instant());
		tasks.save(task);
		events.publishEvent(new TaskCompletionChangedEvent(userId));
		return task;
	}

	/**
	 * A reopened task in a completed project reopens the project. Back to {@code IN_PROGRESS},
	 * it also moves a {@code PENDING} project to {@code IN_PROGRESS}.
	 */
	@Transactional
	public Task reopen(UUID userId, UUID taskId) {
		Task task = find(userId, taskId);
		task.reopen(clock.instant());
		tasks.save(task);
		events.publishEvent(new TaskCompletionChangedEvent(userId));
		if (!task.hasProject()) {
			return task;
		}
		if (task.getStatus() == TaskStatus.IN_PROGRESS) {
			projectStatus.taskStarted(userId, task.getProjectId());
		} else {
			projectStatus.reopenIfCompleted(userId, task.getProjectId());
		}
		return task;
	}

	private Task find(UUID userId, UUID taskId) {
		return tasks.findByIdAndUserId(taskId, userId).orElseThrow(TaskNotFoundException::new);
	}

}
