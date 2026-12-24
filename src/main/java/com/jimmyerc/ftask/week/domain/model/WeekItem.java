package com.jimmyerc.ftask.week.domain.model;

import com.jimmyerc.ftask.shared.domain.exception.ConflictException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;

/** A to-do of the week, without Pomodoros. */
@Getter
public class WeekItem {

	private final UUID id;
	private final UUID userId;
	private String title;
	private LocalDate date;
	private WeekCategory category;
	private int position;
	private final Instant createdAt;
	private Instant doneAt;
	/** Set when the item was converted into a project; never together with {@code taskId}. */
	private UUID projectId;
	private UUID taskId;

	private WeekItem(UUID id, UUID userId, String title, LocalDate date, WeekCategory category, int position,
			Instant createdAt, Instant doneAt, UUID projectId, UUID taskId) {
		this.id = Objects.requireNonNull(id);
		this.userId = Objects.requireNonNull(userId);
		this.title = Objects.requireNonNull(title);
		this.date = date;
		this.category = Objects.requireNonNull(category);
		this.position = position;
		this.createdAt = Objects.requireNonNull(createdAt);
		this.doneAt = doneAt;
		this.projectId = projectId;
		this.taskId = taskId;
	}

	public static WeekItem create(UUID userId, String title, LocalDate date, WeekCategory category, int position,
			Instant now) {
		return new WeekItem(UUID.randomUUID(), userId, title.trim(), date, category, position, now, null, null, null);
	}

	public static WeekItem restore(UUID id, UUID userId, String title, LocalDate date, WeekCategory category,
			int position, Instant createdAt, Instant doneAt, UUID projectId, UUID taskId) {
		return new WeekItem(id, userId, title, date, category, position, createdAt, doneAt, projectId,
				taskId);
	}

	public void rename(String title) {
		this.title = title.trim();
	}

	/** Null removes the date. */
	public void schedule(LocalDate date) {
		this.date = date;
	}

	public void moveTo(WeekCategory category, int position) {
		this.category = category;
		this.position = position;
	}

	/** Marking it twice keeps the first time. A converted item cannot be marked by hand. */
	public void mark(boolean done, Instant now) {
		if (done == isDone()) {
			return;
		}
		if (isLinked()) {
			throw new ConflictException("The item follows its project or task: complete or reopen that instead");
		}
		doneAt = done ? now : null;
	}

	/** From now on it follows the project: done when the project is completed. */
	public void followProject(UUID projectId) {
		requireConvertible();
		this.projectId = projectId;
	}

	/** From now on it follows the task: done when the task is completed. */
	public void followTask(UUID taskId) {
		requireConvertible();
		this.taskId = taskId;
	}

	public void requireConvertible() {
		if (isLinked()) {
			throw new ConflictException("The item was already converted");
		}
		if (isDone()) {
			throw new ConflictException("A done item cannot be converted");
		}
	}

	public boolean isLinked() {
		return projectId != null || taskId != null;
	}

	public boolean isDone() {
		return doneAt != null;
	}

}
