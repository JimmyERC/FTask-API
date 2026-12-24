package com.jimmyerc.ftask.goal.domain.model;

import com.jimmyerc.ftask.shared.domain.exception.ConflictException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;

/** Something to do during the year, without Pomodoros. */
@Getter
public class GoalItem {

	private final UUID id;
	private UUID sectionId;
	private final UUID userId;
	private String title;
	private LocalDate date;
	private boolean recurring;
	private int position;
	private final Instant createdAt;
	private Instant doneAt;
	/** Set when the item was converted into a project; never together with {@code taskId}. */
	private UUID projectId;
	private UUID taskId;

	private GoalItem(UUID id, UUID sectionId, UUID userId, String title, LocalDate date, boolean recurring,
			int position, Instant createdAt, Instant doneAt, UUID projectId, UUID taskId) {
		this.id = Objects.requireNonNull(id);
		this.sectionId = Objects.requireNonNull(sectionId);
		this.userId = Objects.requireNonNull(userId);
		this.title = Objects.requireNonNull(title);
		this.date = date;
		this.recurring = recurring;
		this.position = position;
		this.createdAt = Objects.requireNonNull(createdAt);
		this.doneAt = doneAt;
		this.projectId = projectId;
		this.taskId = taskId;
	}

	public static GoalItem create(GoalSection section, String title, LocalDate date, boolean recurring, int position,
			Instant now) {
		return new GoalItem(UUID.randomUUID(), section.getId(), section.getUserId(), title.trim(), date, recurring,
				position, now, null, null, null);
	}

	/** The same item {@code years} later, pending again (29 February becomes 28 February). */
	public GoalItem repeatIn(UUID sectionId, int years, Instant now) {
		return new GoalItem(UUID.randomUUID(), sectionId, userId, title, date == null ? null : date.plusYears(years),
				recurring, position, now, null, null, null);
	}

	public static GoalItem restore(UUID id, UUID sectionId, UUID userId, String title, LocalDate date,
			boolean recurring, int position, Instant createdAt, Instant doneAt, UUID projectId, UUID taskId) {
		return new GoalItem(id, sectionId, userId, title, date, recurring, position, createdAt, doneAt, projectId,
				taskId);
	}

	public void rename(String title) {
		this.title = title.trim();
	}

	/** Null removes the date. */
	public void schedule(LocalDate date) {
		this.date = date;
	}

	public void repeatEveryYear(boolean recurring) {
		this.recurring = recurring;
	}

	public void moveTo(UUID sectionId, int position) {
		this.sectionId = sectionId;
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
