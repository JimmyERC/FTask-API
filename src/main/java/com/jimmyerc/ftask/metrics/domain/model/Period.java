package com.jimmyerc.ftask.metrics.domain.model;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;

/** Calendar periods in the user's timezone. Weeks go from Monday to Sunday. */
public enum Period {

	TODAY, WEEK, MONTH, YEAR;

	/** The period that contains {@code now}, as a half-open range {@code [from, to)}. */
	public Range rangeAt(Instant now, ZoneId zone) {
		LocalDate today = now.atZone(zone).toLocalDate();
		LocalDate start = switch (this) {
			case TODAY -> today;
			case WEEK -> today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
			case MONTH -> today.withDayOfMonth(1);
			case YEAR -> today.withDayOfYear(1);
		};
		LocalDate end = switch (this) {
			case TODAY -> start.plusDays(1);
			case WEEK -> start.plusWeeks(1);
			case MONTH -> start.plusMonths(1);
			case YEAR -> start.plusYears(1);
		};
		return new Range(start.atStartOfDay(zone).toInstant(), end.atStartOfDay(zone).toInstant());
	}

	public record Range(Instant from, Instant to) {
	}

}
