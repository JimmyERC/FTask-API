package com.jimmyerc.ftask.week.domain.model;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;

/** A calendar week of the user, from Monday 00:00 to Sunday at midnight in their timezone. */
public record Week(LocalDate monday, ZoneId zone) {

	public static Week at(Instant now, ZoneId zone) {
		LocalDate today = now.atZone(zone).toLocalDate();
		return new Week(today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)), zone);
	}

	public Week previous() {
		return new Week(monday.minusWeeks(1), zone);
	}

	public LocalDate sunday() {
		return monday.plusDays(6);
	}

	public Instant start() {
		return monday.atStartOfDay(zone).toInstant();
	}

	/** Exclusive: the first instant of the next week. */
	public Instant end() {
		return monday.plusWeeks(1).atStartOfDay(zone).toInstant();
	}

	/** The item existed during this week and had not been done before it. */
	public boolean includes(WeekItem item) {
		return item.getCreatedAt().isBefore(end())
				&& (item.getDoneAt() == null || !item.getDoneAt().isBefore(start()));
	}

	/** Whether the item was done by the end of this week. */
	public boolean sawDone(WeekItem item) {
		return item.getDoneAt() != null && item.getDoneAt().isBefore(end());
	}

}
