package com.jimmyerc.ftask.metrics.domain.model;

import java.time.Duration;
import java.time.Instant;

/**
 * When the unfinished tasks would be done if work started now, one Pomodoro after another
 * with the configured breaks in between (none after the last one).
 */
public record FinishEstimate(int pendingTasks, int remainingPomodoros, int shortBreaks, int longBreaks,
		long totalMinutes, Instant finishAt) {

	/**
	 * <pre>
	 * n            = remaining Pomodoros
	 * breaks       = max(0, n - 1)
	 * longBreaks   = floor(breaks / longBreakInterval)
	 * shortBreaks  = breaks - longBreaks
	 * totalMinutes = n * focus + shortBreaks * shortBreak + longBreaks * longBreak
	 * </pre>
	 */
	public static FinishEstimate calculate(RemainingWork work, Timer timer, Instant now) {
		int n = work.remainingPomodoros();
		int breaks = Math.max(0, n - 1);
		int longBreaks = breaks / timer.longBreakInterval();
		int shortBreaks = breaks - longBreaks;
		long totalMinutes = (long) n * timer.focusMinutes() + (long) shortBreaks * timer.shortBreakMinutes()
				+ (long) longBreaks * timer.longBreakMinutes();
		return new FinishEstimate(work.pendingTasks(), n, shortBreaks, longBreaks, totalMinutes,
				now.plus(Duration.ofMinutes(totalMinutes)));
	}

	/**
	 * @param pendingTasks       unfinished tasks
	 * @param remainingPomodoros {@code Σ max(0, estimated - completed)} over them
	 */
	public record RemainingWork(int pendingTasks, int remainingPomodoros) {

		public RemainingWork {
			if (pendingTasks < 0 || remainingPomodoros < 0) {
				throw new IllegalArgumentException("Remaining work cannot be negative");
			}
		}

	}

	public record Timer(int focusMinutes, int shortBreakMinutes, int longBreakMinutes, int longBreakInterval) {

		public Timer {
			if (longBreakInterval < 1) {
				throw new IllegalArgumentException("longBreakInterval must be at least 1");
			}
		}

	}

}
