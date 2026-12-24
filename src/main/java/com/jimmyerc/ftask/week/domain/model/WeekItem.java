package com.jimmyerc.ftask.week.domain.model;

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

	private WeekItem(UUID id, UUID userId, String title, LocalDate date, WeekCategory category, int position,
			Instant createdAt, Instant doneAt) {
		this.id = Objects.requireNonNull(id);
		this.userId = Objects.requireNonNull(userId);
		this.title = Objects.requireNonNull(title);
		this.date = date;
		this.category = Objects.requireNonNull(category);
		this.position = position;
		this.createdAt = Objects.requireNonNull(createdAt);
		this.doneAt = doneAt;
	}

	public static WeekItem create(UUID userId, String title, LocalDate date, WeekCategory category, int position,
			Instant now) {
		return new WeekItem(UUID.randomUUID(), userId, title.trim(), date, category, position, now, null);
	}

	public static WeekItem restore(UUID id, UUID userId, String title, LocalDate date, WeekCategory category,
			int position, Instant createdAt, Instant doneAt) {
		return new WeekItem(id, userId, title, date, category, position, createdAt, doneAt);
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
