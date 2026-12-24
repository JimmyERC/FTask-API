package com.jimmyerc.ftask.task.application;

import com.jimmyerc.ftask.project.domain.model.ProjectPomodoros;
import com.jimmyerc.ftask.project.domain.port.ProjectProgress;
import com.jimmyerc.ftask.task.domain.port.TaskRepository;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Answers the project module from the tasks. */
@Component
class TaskProjectProgress implements ProjectProgress {

	private final TaskRepository tasks;

	TaskProjectProgress(TaskRepository tasks) {
		this.tasks = tasks;
	}

	@Override
	public boolean hasRegisteredPomodoros(UUID projectId) {
		return tasks.anyWithPomodoros(projectId);
	}

	@Override
	public Map<UUID, ProjectPomodoros> pomodorosOf(Collection<UUID> projectIds) {
		return tasks.sumPomodoros(projectIds);
	}

}
