package com.jimmyerc.ftask.task.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.jimmyerc.ftask.shared.domain.exception.ConflictException;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TaskTest {

	private static final Instant NOW = Instant.parse("2026-12-21T12:00:00Z");

	@Test
	void canBeCompletedBeforeReachingTheEstimate() {
		Task task = task(TaskStatus.PENDING, 0);

		task.complete(NOW);

		assertThat(task.getStatus()).isEqualTo(TaskStatus.COMPLETED);
		assertThat(task.getCompletedAt()).isEqualTo(NOW);
	}

	@Test
	void cannotBeCompletedTwice() {
		Task task = task(TaskStatus.COMPLETED, 0);

		assertThatThrownBy(() -> task.complete(NOW)).isInstanceOf(ConflictException.class);
	}

	@Test
	void reopensInProgressWithPomodorosAndPendingWithout() {
		Task withPomodoros = task(TaskStatus.COMPLETED, 3);
		Task without = task(TaskStatus.COMPLETED, 0);

		withPomodoros.reopen(NOW);
		without.reopen(NOW);

		assertThat(withPomodoros.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
		assertThat(without.getStatus()).isEqualTo(TaskStatus.PENDING);
		assertThat(without.getCompletedAt()).isNull();
	}

	@Test
	void onlyACompletedTaskCanBeReopened() {
		assertThatThrownBy(() -> task(TaskStatus.PENDING, 0).reopen(NOW)).isInstanceOf(ConflictException.class);
	}

	@Test
	void theProjectRestoresOnlyTheTasksItCompleted() {
		Task pending = task(TaskStatus.PENDING, 0);
		Task inProgress = task(TaskStatus.IN_PROGRESS, 2);
		Task alreadyDone = task(TaskStatus.COMPLETED, 1);

		for (Task task : new Task[] {pending, inProgress, alreadyDone}) {
			task.completeWithProject(NOW);
		}
		assertThat(pending.getStatus()).isEqualTo(TaskStatus.COMPLETED);
		assertThat(inProgress.getStatus()).isEqualTo(TaskStatus.COMPLETED);

		for (Task task : new Task[] {pending, inProgress, alreadyDone}) {
			task.restoreAfterProjectReopen(NOW);
		}
		assertThat(pending.getStatus()).isEqualTo(TaskStatus.PENDING);
		assertThat(inProgress.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
		assertThat(alreadyDone.getStatus()).isEqualTo(TaskStatus.COMPLETED);
	}

	@Test
	void aPendingTaskThatGotPomodorosComesBackInProgress() {
		Task task = Task.restore(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "Tarea", null, 2, 1,
				TaskStatus.COMPLETED, 0, NOW, NOW, NOW, TaskStatus.PENDING, null, null);

		task.restoreAfterProjectReopen(NOW);

		assertThat(task.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
	}

	private static Task task(TaskStatus status, int completedPomodoros) {
		return Task.restore(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "Tarea", null, 2,
				completedPomodoros, status, 0, NOW, NOW, status == TaskStatus.COMPLETED ? NOW : null, null, null, null);
	}

}
