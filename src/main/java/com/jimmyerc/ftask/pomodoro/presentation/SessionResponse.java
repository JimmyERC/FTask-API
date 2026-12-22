package com.jimmyerc.ftask.pomodoro.presentation;

import com.jimmyerc.ftask.pomodoro.domain.model.PomodoroSession;
import com.jimmyerc.ftask.pomodoro.domain.model.SessionStatus;
import java.time.Instant;
import java.util.UUID;

public record SessionResponse(UUID id, UUID taskId, Instant startedAt, Instant endedAt, SessionStatus status,
		long durationSeconds) {

	static SessionResponse from(PomodoroSession session) {
		return new SessionResponse(session.getId(), session.getTaskId(), session.getStartedAt(), session.getEndedAt(),
				session.getStatus(), session.duration().toSeconds());
	}

}
