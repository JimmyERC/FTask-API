package com.jimmyerc.ftask.goal.domain.model;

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

	private GoalItem(UUID id, UUID sectionId, UUID userId, String title, LocalDate date, boolean recurring,
			int position, Instant createdAt, Instant doneAt) {
		this.id = Objects.requireNonNull(id);
		this.sectionId = Objects.requireNonNull(sectionId);
		this.userId = Objects.requireNonNull(userId);
		this.title = Objects.requireNonNull(title);
		this.date = date;
		this.recurring = recurring;
		this.position = position;
		this.createdAt = Objects.requireNonNull(createdAt);
		this.doneAt = doneAt;
	}

	public static GoalItem create(GoalSection section, String title, LocalDate date, boolean recurring, int position,
			Instant now) {
		return new GoalItem(UUID.randomUUID(), section.getId(), section.getUserId(), title.trim(), date, recurring,
				position, now, null);
	}

	/** The same item {@code years} later, pending again (29 February becomes 28 February). */
	public GoalItem repeatIn(UUID sectionId, int years, Instant now) {
		return new GoalItem(UUID.randomUUID(), sectionId, userId, title, date == null ? null : date.plusYears(years),
				recurring, position, now, null);
	}

	public static GoalItem restore(UUID id, UUID sectionId, UUID userId, String title, LocalDate date,
			boolean recurring, int position, Instant createdAt, Instant doneAt) {
		return new GoalItem(id, sectionId, userId, title, date, recurring, position, createdAt, doneAt);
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

	/** Marking it twice keeps the first time. */
	public void mark(boolean done, Instant now) {
		if (done != isDone()) {
			doneAt = done ? now : null;
		}
	}

	public boolean isDone() {
		return doneAt != null;
	}

}
