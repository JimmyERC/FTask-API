package com.jimmyerc.ftask.task.application;

import com.jimmyerc.ftask.project.application.ManageProjectsUseCase;
import com.jimmyerc.ftask.shared.domain.exception.InvalidRequestException;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Turns a to-do without Pomodoros (week or goal modules) into a task or a project. */
@Service
public class CreateWorkFromItemUseCase {

	private static final int PROJECT_NAME_MAX = 100;

	private final ManageProjectsUseCase projects;
	private final ManageTasksUseCase tasks;

	public CreateWorkFromItemUseCase(ManageProjectsUseCase projects, ManageTasksUseCase tasks) {
		this.projects = projects;
		this.tasks = tasks;
	}

	/**
	 * @param projectId null for a task without a project
	 * @return the id of the new task
	 */
	@Transactional
	public UUID createTask(UUID userId, String title, NewTask task, UUID projectId) {
		String name = task.name() == null ? title : task.name();
		return tasks.create(userId, projectId, name, null, task.estimatedPomodoros()).getId();
	}

	/**
	 * The project has no estimate of its own: it comes from its first tasks.
	 *
	 * @param name null to use the title of the item
	 * @return the id of the new project
	 */
	@Transactional
	public UUID createProject(UUID userId, String title, String name, List<NewTask> firstTasks) {
		String projectName = name == null ? title : name;
		if (projectName.length() > PROJECT_NAME_MAX) {
			throw new InvalidRequestException(
					"The title is too long for a project: send a name of up to " + PROJECT_NAME_MAX + " characters");
		}
		UUID projectId = projects.create(userId, projectName, null).getId();
		firstTasks.forEach(task -> tasks.create(userId, projectId, task.name(), null, task.estimatedPomodoros()));
		return projectId;
	}

	public record NewTask(String name, int estimatedPomodoros) {
	}

}
