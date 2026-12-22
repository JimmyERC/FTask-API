package com.jimmyerc.ftask.project.domain.model;

import com.jimmyerc.ftask.shared.domain.exception.ConflictException;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;

@Getter
public class Project {

	private final UUID id;
	private final UUID userId;
	private String name;
	private String description;
	private ProjectStatus status;
	private final Instant createdAt;
	private Instant updatedAt;
	private Instant completedAt;
	private Instant deletedAt;

	private Project(UUID id, UUID userId, String name, String description, ProjectStatus status, Instant createdAt,
			Instant updatedAt, Instant completedAt, Instant deletedAt) {
		this.id = Objects.requireNonNull(id);
		this.userId = Objects.requireNonNull(userId);
		this.name = Objects.requireNonNull(name);
		this.description = description;
		this.status = Objects.requireNonNull(status);
		this.createdAt = Objects.requireNonNull(createdAt);
		this.updatedAt = Objects.requireNonNull(updatedAt);
		this.completedAt = completedAt;
		this.deletedAt = deletedAt;
	}

	/** A new project starts as {@code PENDING}. */
	public static Project create(UUID userId, String name, String description, Instant now) {
		return new Project(UUID.randomUUID(), userId, name.trim(), blankToNull(description), ProjectStatus.PENDING,
				now, now, null, null);
	}

	public static Project restore(UUID id, UUID userId, String name, String description, ProjectStatus status,
			Instant createdAt, Instant updatedAt, Instant completedAt, Instant deletedAt) {
		return new Project(id, userId, name, description, status, createdAt, updatedAt, completedAt, deletedAt);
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

	/** Marked by hand; its tasks are completed with it (see the task module). */
	public void complete(Instant now) {
		if (status == ProjectStatus.COMPLETED) {
			throw new ConflictException("The project is already completed");
		}
		status = ProjectStatus.COMPLETED;
		completedAt = now;
		updatedAt = now;
	}

	/**
	 * Goes back to {@code IN_PROGRESS} if any of its tasks has Pomodoros, otherwise to {@code PENDING}.
	 */
	public void reopen(boolean hasRegisteredPomodoros, Instant now) {
		if (status != ProjectStatus.COMPLETED) {
			throw new ConflictException("Only a completed project can be reopened");
		}
		status = hasRegisteredPomodoros ? ProjectStatus.IN_PROGRESS : ProjectStatus.PENDING;
		completedAt = null;
		updatedAt = now;
	}

	/** A task of the project started: {@code PENDING} becomes {@code IN_PROGRESS}; other statuses stay. */
	public void startProgress(Instant now) {
		if (status == ProjectStatus.PENDING) {
			status = ProjectStatus.IN_PROGRESS;
			updatedAt = now;
		}
	}

	/** Soft delete: the project and its tasks disappear, its Pomodoro sessions stay for the metrics. */
	public void delete(Instant now) {
		deletedAt = now;
		updatedAt = now;
	}

	public boolean isDeleted() {
		return deletedAt != null;
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}

}
