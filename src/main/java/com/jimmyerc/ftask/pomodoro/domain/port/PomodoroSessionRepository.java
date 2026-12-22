package com.jimmyerc.ftask.pomodoro.domain.port;

import com.jimmyerc.ftask.pomodoro.domain.model.PomodoroSession;
import java.util.List;
import java.util.UUID;

public interface PomodoroSessionRepository {

	PomodoroSession save(PomodoroSession session);

	/** Newest first. */
	List<PomodoroSession> findAllByTaskId(UUID taskId);

}
