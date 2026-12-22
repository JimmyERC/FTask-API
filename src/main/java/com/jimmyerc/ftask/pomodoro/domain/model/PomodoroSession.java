package com.jimmyerc.ftask.pomodoro.domain.model;

import com.jimmyerc.ftask.shared.domain.exception.InvalidRequestException;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;

/**
 * A focus session, recorded by the frontend when it ends. Breaks are not recorded.
 * Interrupted sessions keep their real duration for the time metrics.
 */
@Getter
public class PomodoroSession {

	/** Room for the difference between the device clock and the server clock. */
	static final Duration CLOCK_TOLERANCE = Duration.ofMinutes(2);
	static final Duration MAX_DURATION = Duration.ofHours(24);

	private final UUID id;
	private final UUID userId;
	private final UUID taskId;
	private final Instant startedAt;
	private final Instant endedAt;
	private final SessionStatus status;
	private final Instant createdAt;

	private PomodoroSession(UUID id, UUID userId, UUID taskId, Instant startedAt, Instant endedAt,
			SessionStatus status, Instant createdAt) {
		this.id = Objects.requireNonNull(id);
		this.userId = Objects.requireNonNull(userId);
		this.taskId = Objects.requireNonNull(taskId);
		this.startedAt = Objects.requireNonNull(startedAt);
		this.endedAt = Objects.requireNonNull(endedAt);
		this.status = Objects.requireNonNull(status);
		this.createdAt = Objects.requireNonNull(createdAt);
	}

	public static PomodoroSession record(UUID userId, UUID taskId, Instant startedAt, Instant endedAt,
			SessionStatus status, Instant now) {
		if (!endedAt.isAfter(startedAt)) {
			throw new InvalidRequestException("endedAt must be after startedAt");
		}
		if (endedAt.isAfter(now.plus(CLOCK_TOLERANCE))) {
			throw new InvalidRequestException("endedAt cannot be in the future");
		}
		if (Duration.between(startedAt, endedAt).compareTo(MAX_DURATION) > 0) {
			throw new InvalidRequestException("A session cannot last more than 24 hours");
		}
		return new PomodoroSession(UUID.randomUUID(), userId, taskId, startedAt, endedAt, status, now);
	}

	public static PomodoroSession restore(UUID id, UUID userId, UUID taskId, Instant startedAt, Instant endedAt,
			SessionStatus status, Instant createdAt) {
		return new PomodoroSession(id, userId, taskId, startedAt, endedAt, status, createdAt);
	}

	public Duration duration() {
		return Duration.between(startedAt, endedAt);
	}

	public boolean isCompleted() {
		return status == SessionStatus.COMPLETED;
	}

}
