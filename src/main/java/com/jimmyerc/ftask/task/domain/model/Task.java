package com.jimmyerc.ftask.task.domain.model;

import com.jimmyerc.ftask.shared.domain.exception.ConflictException;
import com.jimmyerc.ftask.shared.domain.exception.InvalidRequestException;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;

@Getter
public class Task {

	private final UUID id;
	/** Null when the task does not belong to any project. */
	private final UUID projectId;
	private final UUID userId;
	private String name;
	private String description;
	private int estimatedPomodoros;
	private int completedPomodoros;
	private TaskStatus status;
	/** Order inside its project, or among the tasks without a project. */
	private int position;
	private final Instant createdAt;
	private Instant updatedAt;
	private Instant completedAt;
	/** Set only while the task is completed because its project was: lets the project reopen it as it was. */
	private TaskStatus statusBeforeProjectCompletion;
	/** Completed and taken out of the lists; it still counts everywhere else. */
	private Instant clearedAt;
	private Instant deletedAt;

	private Task(UUID id, UUID projectId, UUID userId, String name, String description, int estimatedPomodoros,
			int completedPomodoros, TaskStatus status, int position, Instant createdAt, Instant updatedAt,
			Instant completedAt, TaskStatus statusBeforeProjectCompletion, Instant clearedAt, Instant deletedAt) {
		this.id = Objects.requireNonNull(id);
		this.projectId = projectId;
		this.userId = Objects.requireNonNull(userId);
		this.name = Objects.requireNonNull(name);
		this.description = description;
		this.estimatedPomodoros = estimatedPomodoros;
		this.completedPomodoros = completedPomodoros;
		this.status = Objects.requireNonNull(status);
		this.position = position;
		this.createdAt = Objects.requireNonNull(createdAt);
		this.updatedAt = Objects.requireNonNull(updatedAt);
		this.completedAt = completedAt;
		this.statusBeforeProjectCompletion = statusBeforeProjectCompletion;
		this.clearedAt = clearedAt;
		this.deletedAt = deletedAt;
	}

	/** A new task starts as {@code PENDING} with no Pomodoros done. */
	public static Task create(UUID projectId, UUID userId, String name, String description, int estimatedPomodoros,
			int position, Instant now) {
		requirePositive(estimatedPomodoros);
		return new Task(UUID.randomUUID(), projectId, userId, name.trim(), blankToNull(description),
				estimatedPomodoros, 0, TaskStatus.PENDING, position, now, now, null, null, null, null);
	}

	public static Task restore(UUID id, UUID projectId, UUID userId, String name, String description,
			int estimatedPomodoros, int completedPomodoros, TaskStatus status, int position, Instant createdAt,
			Instant updatedAt, Instant completedAt, TaskStatus statusBeforeProjectCompletion, Instant clearedAt,
			Instant deletedAt) {
		return new Task(id, projectId, userId, name, description, estimatedPomodoros, completedPomodoros, status,
				position, createdAt, updatedAt, completedAt, statusBeforeProjectCompletion, clearedAt,
				deletedAt);
	}

	public void rename(String name, Instant now) {
		this.name = name.trim();
		updatedAt = now;
	}

	/** A blank description removes it. */
	public void describe(String description, Instant now) {
		this.description = blankToNull(description);
		updatedAt = now;
	}

	public void estimate(int estimatedPomodoros, Instant now) {
		requirePositive(estimatedPomodoros);
		this.estimatedPomodoros = estimatedPomodoros;
		updatedAt = now;
	}

	public void moveTo(int position) {
		this.position = position;
	}

	public boolean hasProject() {
		return projectId != null;
	}

	public boolean hasPomodoros() {
		return completedPomodoros > 0;
	}

	/** By hand, at any time, even before reaching the estimate. */
	public void complete(Instant now) {
		if (status == TaskStatus.COMPLETED) {
			throw new ConflictException("The task is already completed");
		}
		markCompleted(now);
		statusBeforeProjectCompletion = null;
	}

	/**
	 * Back to {@code IN_PROGRESS} if it has Pomodoros, otherwise to {@code PENDING}; also back to
	 * the lists if it was cleared.
	 */
	public void reopen(Instant now) {
		if (status != TaskStatus.COMPLETED) {
			throw new ConflictException("Only a completed task can be reopened");
		}
		status = hasPomodoros() ? TaskStatus.IN_PROGRESS : TaskStatus.PENDING;
		completedAt = null;
		statusBeforeProjectCompletion = null;
		clearedAt = null;
		updatedAt = now;
	}

	/** Its project was completed. Tasks already completed stay as they are. */
	public void completeWithProject(Instant now) {
		if (status == TaskStatus.COMPLETED) {
			return;
		}
		statusBeforeProjectCompletion = status;
		markCompleted(now);
	}

	/**
	 * Its project was reopened: only a task completed by the project goes back to its previous
	 * status, or to {@code IN_PROGRESS} if it got Pomodoros in the meantime.
	 */
	public void restoreAfterProjectReopen(Instant now) {
		if (status != TaskStatus.COMPLETED || statusBeforeProjectCompletion == null) {
			return;
		}
		status = statusBeforeProjectCompletion == TaskStatus.PENDING && hasPomodoros()
				? TaskStatus.IN_PROGRESS
				: statusBeforeProjectCompletion;
		completedAt = null;
		statusBeforeProjectCompletion = null;
		updatedAt = now;
	}

	/**
	 * A focus session was recorded on this task. The first one moves a {@code PENDING} task to
	 * {@code IN_PROGRESS}; only completed sessions add a Pomodoro, even past the estimate and even
	 * when the task is already completed. With {@code autoComplete}, reaching the estimate completes it.
	 *
	 * @return true if the task has just started (it was {@code PENDING})
	 */
	public boolean registerSession(boolean completedSession, boolean autoComplete, Instant now) {
		boolean started = status == TaskStatus.PENDING;
		if (started) {
			status = TaskStatus.IN_PROGRESS;
		}
		if (completedSession) {
			completedPomodoros++;
		}
		if (autoComplete && status != TaskStatus.COMPLETED && completedPomodoros >= estimatedPomodoros) {
			markCompleted(now);
			statusBeforeProjectCompletion = null;
		}
		updatedAt = now;
		return started;
	}

	private void markCompleted(Instant now) {
		status = TaskStatus.COMPLETED;
		completedAt = now;
		updatedAt = now;
	}

	public void delete(Instant now) {
		deletedAt = now;
		updatedAt = now;
	}

	private static void requirePositive(int estimatedPomodoros) {
		if (estimatedPomodoros < 1) {
			throw new InvalidRequestException("A task needs at least one estimated Pomodoro");
		}
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}

}
