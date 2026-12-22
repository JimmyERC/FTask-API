package com.jimmyerc.ftask.pomodoro.domain.model;

import com.jimmyerc.ftask.shared.domain.exception.InvalidRequestException;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;

/**
 * Per-user timer settings. The timer itself runs in the frontend: {@code autoStartBreaks}
 * and {@code autoStartFocus} are only stored here for it.
 */
@Getter
public class PomodoroSettings {

	public static final int MIN_MINUTES = 1;
	/** Five hours. */
	public static final int MAX_MINUTES = 300;
	public static final int MIN_LONG_BREAK_INTERVAL = 1;
	public static final int MAX_LONG_BREAK_INTERVAL = 10;

	private final UUID userId;
	private int focusMinutes;
	private int shortBreakMinutes;
	private int longBreakMinutes;
	private int longBreakInterval;
	private boolean autoCompleteTasks;
	private boolean autoStartBreaks;
	private boolean autoStartFocus;
	private Instant updatedAt;

	private PomodoroSettings(UUID userId, int focusMinutes, int shortBreakMinutes, int longBreakMinutes,
			int longBreakInterval, boolean autoCompleteTasks, boolean autoStartBreaks, boolean autoStartFocus,
			Instant updatedAt) {
		this.userId = Objects.requireNonNull(userId);
		this.focusMinutes = focusMinutes;
		this.shortBreakMinutes = shortBreakMinutes;
		this.longBreakMinutes = longBreakMinutes;
		this.longBreakInterval = longBreakInterval;
		this.autoCompleteTasks = autoCompleteTasks;
		this.autoStartBreaks = autoStartBreaks;
		this.autoStartFocus = autoStartFocus;
		this.updatedAt = Objects.requireNonNull(updatedAt);
	}

	/** 25 / 5 / 15 minutes, long break every 4 Pomodoros, every switch off. */
	public static PomodoroSettings defaultsFor(UUID userId, Instant now) {
		return new PomodoroSettings(userId, 25, 5, 15, 4, false, false, false, now);
	}

	public static PomodoroSettings restore(UUID userId, int focusMinutes, int shortBreakMinutes,
			int longBreakMinutes, int longBreakInterval, boolean autoCompleteTasks, boolean autoStartBreaks,
			boolean autoStartFocus, Instant updatedAt) {
		return new PomodoroSettings(userId, focusMinutes, shortBreakMinutes, longBreakMinutes, longBreakInterval,
				autoCompleteTasks, autoStartBreaks, autoStartFocus, updatedAt);
	}

	/** Partial update: null values do not change. Every value is checked before anything changes. */
	public void update(Changes changes, Instant now) {
		requireMinutes("focusMinutes", changes.focusMinutes());
		requireMinutes("shortBreakMinutes", changes.shortBreakMinutes());
		requireMinutes("longBreakMinutes", changes.longBreakMinutes());
		Integer interval = changes.longBreakInterval();
		if (interval != null && (interval < MIN_LONG_BREAK_INTERVAL || interval > MAX_LONG_BREAK_INTERVAL)) {
			throw new InvalidRequestException("longBreakInterval must be between 1 and 10");
		}
		if (changes.focusMinutes() != null) {
			focusMinutes = changes.focusMinutes();
		}
		if (changes.shortBreakMinutes() != null) {
			shortBreakMinutes = changes.shortBreakMinutes();
		}
		if (changes.longBreakMinutes() != null) {
			longBreakMinutes = changes.longBreakMinutes();
		}
		if (interval != null) {
			longBreakInterval = interval;
		}
		if (changes.autoCompleteTasks() != null) {
			autoCompleteTasks = changes.autoCompleteTasks();
		}
		if (changes.autoStartBreaks() != null) {
			autoStartBreaks = changes.autoStartBreaks();
		}
		if (changes.autoStartFocus() != null) {
			autoStartFocus = changes.autoStartFocus();
		}
		updatedAt = now;
	}

	private static void requireMinutes(String field, Integer minutes) {
		if (minutes != null && (minutes < MIN_MINUTES || minutes > MAX_MINUTES)) {
			throw new InvalidRequestException(field + " must be between 1 and 300 minutes");
		}
	}

	public record Changes(Integer focusMinutes, Integer shortBreakMinutes, Integer longBreakMinutes,
			Integer longBreakInterval, Boolean autoCompleteTasks, Boolean autoStartBreaks, Boolean autoStartFocus) {
	}

}
