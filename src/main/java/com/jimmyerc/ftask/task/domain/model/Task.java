package com.jimmyerc.ftask.task.domain.model;

import com.jimmyerc.ftask.shared.domain.exception.InvalidRequestException;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;

@Getter
public class Task {

	private final UUID id;
	private final UUID projectId;
	private final UUID userId;
	private String name;
	private String description;
	private int estimatedPomodoros;
	private int completedPomodoros;
	private TaskStatus status;
	private final Instant createdAt;
	private Instant updatedAt;
	private Instant completedAt;
	private Instant deletedAt;

	private Task(UUID id, UUID projectId, UUID userId, String name, String description, int estimatedPomodoros,
			int completedPomodoros, TaskStatus status, Instant createdAt, Instant updatedAt, Instant completedAt,
			Instant deletedAt) {
		this.id = Objects.requireNonNull(id);
		this.projectId = Objects.requireNonNull(projectId);
		this.userId = Objects.requireNonNull(userId);
		this.name = Objects.requireNonNull(name);
		this.description = description;
		this.estimatedPomodoros = estimatedPomodoros;
		this.completedPomodoros = completedPomodoros;
		this.status = Objects.requireNonNull(status);
		this.createdAt = Objects.requireNonNull(createdAt);
		this.updatedAt = Objects.requireNonNull(updatedAt);
		this.completedAt = completedAt;
		this.deletedAt = deletedAt;
	}

	/** A new task starts as {@code PENDING} with no Pomodoros done. */
	public static Task create(UUID projectId, UUID userId, String name, String description, int estimatedPomodoros,
			Instant now) {
		requirePositive(estimatedPomodoros);
		return new Task(UUID.randomUUID(), projectId, userId, name.trim(), blankToNull(description),
				estimatedPomodoros, 0, TaskStatus.PENDING, now, now, null, null);
	}

	public static Task restore(UUID id, UUID projectId, UUID userId, String name, String description,
			int estimatedPomodoros, int completedPomodoros, TaskStatus status, Instant createdAt, Instant updatedAt,
			Instant completedAt, Instant deletedAt) {
		return new Task(id, projectId, userId, name, description, estimatedPomodoros, completedPomodoros, status,
				createdAt, updatedAt, completedAt, deletedAt);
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
