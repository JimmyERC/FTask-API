package com.jimmyerc.ftask.pomodoro.application;

import com.jimmyerc.ftask.pomodoro.domain.model.PomodoroSession;
import com.jimmyerc.ftask.pomodoro.domain.model.SessionStatus;
import com.jimmyerc.ftask.pomodoro.domain.port.PomodoroSessionRepository;
import com.jimmyerc.ftask.project.application.ChangeProjectStatusUseCase;
import com.jimmyerc.ftask.task.domain.event.TaskCompletionChangedEvent;
import com.jimmyerc.ftask.task.domain.exception.TaskNotFoundException;
import com.jimmyerc.ftask.task.domain.model.Task;
import com.jimmyerc.ftask.task.domain.model.TaskStatus;
import com.jimmyerc.ftask.task.domain.port.TaskRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RecordSessionUseCase {

	private final PomodoroSessionRepository sessions;
	private final TaskRepository tasks;
	private final PomodoroSettingsUseCase settings;
	private final ChangeProjectStatusUseCase projectStatus;
	private final ApplicationEventPublisher events;
	private final Clock clock;

	public RecordSessionUseCase(PomodoroSessionRepository sessions, TaskRepository tasks,
			PomodoroSettingsUseCase settings, ChangeProjectStatusUseCase projectStatus,
			ApplicationEventPublisher events, Clock clock) {
		this.sessions = sessions;
		this.tasks = tasks;
		this.settings = settings;
		this.projectStatus = projectStatus;
		this.events = events;
		this.clock = clock;
	}

	/**
	 * Records a finished focus session and updates the task: first session → task and project
	 * {@code IN_PROGRESS}; completed session → one more Pomodoro; with {@code autoCompleteTasks},
	 * reaching the estimate completes the task. Completed tasks accept sessions too.
	 * <p>
	 * The frontend sends a session again when it did not get the answer: the one already recorded
	 * is returned and nothing changes. The task is locked so two copies at once count only one.
	 */
	@Transactional
	public Result record(UUID userId, UUID taskId, Instant startedAt, Instant endedAt, SessionStatus status) {
		Task task = tasks.findByIdAndUserIdForUpdate(taskId, userId).orElseThrow(TaskNotFoundException::new);
		Instant now = clock.instant();
		PomodoroSession received = PomodoroSession.record(userId, taskId, startedAt, endedAt, status, now);
		Optional<PomodoroSession> recorded = sessions.findSameAs(received);
		if (recorded.isPresent()) {
			return new Result(recorded.get(), task);
		}
		PomodoroSession session = sessions.save(received);

		boolean autoComplete = settings.get(userId).isAutoCompleteTasks();
		TaskStatus before = task.getStatus();
		boolean started = task.registerSession(session.isCompleted(), autoComplete, now);
		tasks.save(task);
		if (task.getStatus() == TaskStatus.COMPLETED && before != TaskStatus.COMPLETED) {
			events.publishEvent(new TaskCompletionChangedEvent(userId));
		}
		if (started && task.hasProject()) {
			projectStatus.taskStarted(userId, task.getProjectId());
		}
		return new Result(session, task);
	}

	@Transactional(readOnly = true)
	public List<PomodoroSession> list(UUID userId, UUID taskId) {
		findTask(userId, taskId);
		return sessions.findAllByTaskId(taskId);
	}

	private Task findTask(UUID userId, UUID taskId) {
		return tasks.findByIdAndUserId(taskId, userId).orElseThrow(TaskNotFoundException::new);
	}

	public record Result(PomodoroSession session, Task task) {
	}

}
