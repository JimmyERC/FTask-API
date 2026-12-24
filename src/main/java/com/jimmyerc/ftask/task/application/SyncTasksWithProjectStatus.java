package com.jimmyerc.ftask.task.application;

import com.jimmyerc.ftask.project.domain.event.ProjectCompletedEvent;
import com.jimmyerc.ftask.project.domain.event.ProjectReopenedEvent;
import com.jimmyerc.ftask.task.domain.event.TaskCompletionChangedEvent;
import com.jimmyerc.ftask.task.domain.model.Task;
import com.jimmyerc.ftask.task.domain.port.TaskRepository;
import java.time.Clock;
import java.time.Instant;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Runs inside the project's transaction. */
@Component
class SyncTasksWithProjectStatus {

	private final TaskRepository tasks;
	private final ApplicationEventPublisher events;
	private final Clock clock;

	SyncTasksWithProjectStatus(TaskRepository tasks, ApplicationEventPublisher events, Clock clock) {
		this.tasks = tasks;
		this.events = events;
		this.clock = clock;
	}

	@EventListener
	void on(ProjectCompletedEvent event) {
		Instant now = clock.instant();
		for (Task task : tasks.findAllByProjectId(event.projectId(), null)) {
			task.completeWithProject(now);
			tasks.save(task);
		}
		events.publishEvent(new TaskCompletionChangedEvent(event.userId()));
	}

	@EventListener
	void on(ProjectReopenedEvent event) {
		Instant now = clock.instant();
		for (Task task : tasks.findAllByProjectId(event.projectId(), null)) {
			task.restoreAfterProjectReopen(now);
			tasks.save(task);
		}
		events.publishEvent(new TaskCompletionChangedEvent(event.userId()));
	}

}
