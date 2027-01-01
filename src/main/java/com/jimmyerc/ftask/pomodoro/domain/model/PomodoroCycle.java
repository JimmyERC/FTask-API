package com.jimmyerc.ftask.pomodoro.domain.model;

import com.jimmyerc.ftask.shared.domain.exception.InvalidRequestException;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;

/**
 * The Pomodoros completed since the last long break. It starts again at the long break, by hand
 * or when the user was away for too long; the change of day does not matter.
 */
@Getter
public class PomodoroCycle {

	private final UUID userId;
	private int completed;
	/** When the last completed Pomodoro ended, or null if there is none. */
	private Instant lastCompletedAt;

	private PomodoroCycle(UUID userId, int completed, Instant lastCompletedAt) {
		this.userId = Objects.requireNonNull(userId);
		this.completed = completed;
		this.lastCompletedAt = lastCompletedAt;
	}

	public static PomodoroCycle startFor(UUID userId) {
		return new PomodoroCycle(userId, 0, null);
	}

	public static PomodoroCycle restore(UUID userId, int completed, Instant lastCompletedAt) {
		return new PomodoroCycle(userId, completed, lastCompletedAt);
	}

	/** Away for longer than twice the long break, the next Pomodoro is the first of a new cycle. */
	public static Duration idleLimit(PomodoroSettings settings) {
		return Duration.ofMinutes(settings.getLongBreakMinutes()).multipliedBy(2);
	}

	/** What a Pomodoro that starts at {@code startedAt} is in the cycle. */
	public Position positionAt(Instant startedAt, PomodoroSettings settings) {
		int interval = settings.getLongBreakInterval();
		// The interval may have been lowered in the middle of a cycle.
		int round = Math.min(completedAt(startedAt, settings) + 1, interval);
		return new Position(round, interval, round == interval ? BreakType.LONG : BreakType.SHORT);
	}

	/**
	 * Counts a Pomodoro. {@code startedAt} is when it really started, before any pause. One that
	 * does not end after the last is a repeated request, and changes nothing.
	 */
	public void complete(Instant startedAt, Instant endedAt, PomodoroSettings settings, Instant now) {
		if (!endedAt.isAfter(startedAt)) {
			throw new InvalidRequestException("endedAt must be after startedAt");
		}
		if (endedAt.isAfter(now.plus(PomodoroSession.CLOCK_TOLERANCE))) {
			throw new InvalidRequestException("endedAt cannot be in the future");
		}
		// The database keeps fewer decimals than an Instant, and a repeated one has to match.
		Instant end = endedAt.truncatedTo(ChronoUnit.MILLIS);
		if (lastCompletedAt != null && !end.isAfter(lastCompletedAt)) {
			return;
		}
		boolean longBreak = positionAt(startedAt, settings).nextBreak() == BreakType.LONG;
		completed = longBreak ? 0 : completedAt(startedAt, settings) + 1;
		lastCompletedAt = end;
	}

	public void reset() {
		completed = 0;
	}

	private int completedAt(Instant startedAt, PomodoroSettings settings) {
		boolean away = lastCompletedAt != null && startedAt.isAfter(lastCompletedAt.plus(idleLimit(settings)));
		return away ? 0 : completed;
	}

	/** {@code round} goes from 1 to {@code interval}; {@code nextBreak} is the one that follows it. */
	public record Position(int round, int interval, BreakType nextBreak) {
	}

}
