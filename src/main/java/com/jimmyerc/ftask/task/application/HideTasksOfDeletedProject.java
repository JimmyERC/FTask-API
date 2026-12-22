package com.jimmyerc.ftask.task.application;

import com.jimmyerc.ftask.project.domain.event.ProjectDeletedEvent;
import com.jimmyerc.ftask.task.domain.port.TaskRepository;
import java.time.Clock;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Pomodoro sessions are not touched: they stay for the metrics. */
@Component
class HideTasksOfDeletedProject {

	private final TaskRepository tasks;
	private final Clock clock;

	HideTasksOfDeletedProject(TaskRepository tasks, Clock clock) {
		this.tasks = tasks;
		this.clock = clock;
	}

	@EventListener
	void on(ProjectDeletedEvent event) {
		tasks.deleteAllByProjectId(event.projectId(), clock.instant());
	}

}
