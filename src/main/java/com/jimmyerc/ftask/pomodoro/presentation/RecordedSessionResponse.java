package com.jimmyerc.ftask.pomodoro.presentation;

import com.jimmyerc.ftask.pomodoro.application.RecordSessionUseCase;
import com.jimmyerc.ftask.task.domain.model.Task;
import com.jimmyerc.ftask.task.domain.model.TaskStatus;
import java.util.UUID;

/** The session plus the task as it is after recording it, so the frontend can refresh it. */
public record RecordedSessionResponse(SessionResponse session, TaskState task) {

	static RecordedSessionResponse from(RecordSessionUseCase.Result result) {
		Task task = result.task();
		return new RecordedSessionResponse(SessionResponse.from(result.session()), new TaskState(task.getId(),
				task.getStatus(), task.getEstimatedPomodoros(), task.getCompletedPomodoros()));
	}

	public record TaskState(UUID id, TaskStatus status, int estimatedPomodoros, int completedPomodoros) {
	}

}
