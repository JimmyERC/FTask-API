package com.jimmyerc.ftask.pomodoro.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;

@Getter
public class PomodoroSettings {

	private final UUID userId;
	private int focusMinutes;
	private int shortBreakMinutes;
	private int longBreakMinutes;
	private int longBreakInterval;
	private boolean autoCompleteTasks;
	private Instant updatedAt;

	private PomodoroSettings(UUID userId, int focusMinutes, int shortBreakMinutes, int longBreakMinutes,
			int longBreakInterval, boolean autoCompleteTasks, Instant updatedAt) {
		this.userId = Objects.requireNonNull(userId);
		this.focusMinutes = focusMinutes;
		this.shortBreakMinutes = shortBreakMinutes;
		this.longBreakMinutes = longBreakMinutes;
		this.longBreakInterval = longBreakInterval;
		this.autoCompleteTasks = autoCompleteTasks;
		this.updatedAt = Objects.requireNonNull(updatedAt);
	}

	/** 25 / 5 / 15 minutes, long break every 4 pomodoros, no auto-complete. */
	public static PomodoroSettings defaultsFor(UUID userId, Instant now) {
		return new PomodoroSettings(userId, 25, 5, 15, 4, false, now);
	}

	public static PomodoroSettings restore(UUID userId, int focusMinutes, int shortBreakMinutes,
			int longBreakMinutes, int longBreakInterval, boolean autoCompleteTasks, Instant updatedAt) {
		return new PomodoroSettings(userId, focusMinutes, shortBreakMinutes, longBreakMinutes, longBreakInterval,
				autoCompleteTasks, updatedAt);
	}

}
