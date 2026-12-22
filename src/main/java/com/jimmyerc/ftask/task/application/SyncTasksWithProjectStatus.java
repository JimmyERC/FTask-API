package com.jimmyerc.ftask.task.application;

import com.jimmyerc.ftask.project.domain.event.ProjectCompletedEvent;
import com.jimmyerc.ftask.project.domain.event.ProjectReopenedEvent;
import com.jimmyerc.ftask.task.domain.model.Task;
import com.jimmyerc.ftask.task.domain.port.TaskRepository;
import java.time.Clock;
import java.time.Instant;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Runs inside the project's transaction. */
@Component
class SyncTasksWithProjectStatus {

	private final TaskRepository tasks;
	private final Clock clock;

	SyncTasksWithProjectStatus(TaskRepository tasks, Clock clock) {
		this.tasks = tasks;
		this.clock = clock;
	}

	@EventListener
	void on(ProjectCompletedEvent event) {
		Instant now = clock.instant();
		for (Task task : tasks.findAllByProjectId(event.projectId(), null)) {
			task.completeWithProject(now);
			tasks.save(task);
		}
	}

	@EventListener
	void on(ProjectReopenedEvent event) {
		Instant now = clock.instant();
		for (Task task : tasks.findAllByProjectId(event.projectId(), null)) {
			task.restoreAfterProjectReopen(now);
			tasks.save(task);
		}
	}

}
