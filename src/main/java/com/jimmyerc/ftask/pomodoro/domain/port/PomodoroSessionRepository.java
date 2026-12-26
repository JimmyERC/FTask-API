package com.jimmyerc.ftask.pomodoro.domain.port;

import com.jimmyerc.ftask.pomodoro.domain.model.PomodoroSession;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PomodoroSessionRepository {

	PomodoroSession save(PomodoroSession session);

	/** The session already recorded with the same task, times and status, if any. */
	Optional<PomodoroSession> findSameAs(PomodoroSession session);

	/** Newest first. */
	List<PomodoroSession> findAllByTaskId(UUID taskId);

}
