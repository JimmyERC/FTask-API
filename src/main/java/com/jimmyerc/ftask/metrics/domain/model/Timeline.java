package com.jimmyerc.ftask.metrics.domain.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Focus work of a period split into equal steps; the ones without sessions are there with zeroes. */
public record Timeline(Granularity granularity, List<Point> points) {

	/**
	 * @param from    first day of the period
	 * @param to      day after the last one
	 * @param focused work by the first day of its step
	 */
	public static Timeline fill(Granularity granularity, LocalDate from, LocalDate to,
			Map<LocalDate, Focus> focused) {
		List<Point> points = new ArrayList<>();
		for (LocalDate date = from; date.isBefore(to); date = granularity.next(date)) {
			points.add(new Point(date, focused.getOrDefault(date, Focus.NONE)));
		}
		return new Timeline(granularity, List.copyOf(points));
	}

	public enum Granularity {

		DAY, MONTH;

		/** A year is read by month; anything shorter, by day. */
		public static Granularity of(Period period) {
			return period == Period.YEAR ? MONTH : DAY;
		}

		private LocalDate next(LocalDate date) {
			return this == MONTH ? date.plusMonths(1) : date.plusDays(1);
		}

	}

	/** @param date first day of the step */
	public record Point(LocalDate date, Focus focus) {
	}

	/**
	 * @param completedPomodoros completed focus sessions
	 * @param focusSeconds       time of every focus session, interrupted ones included
	 */
	public record Focus(long completedPomodoros, long focusSeconds) {

		static final Focus NONE = new Focus(0, 0);

	}

}
