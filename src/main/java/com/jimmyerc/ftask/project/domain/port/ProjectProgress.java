package com.jimmyerc.ftask.project.domain.port;

import com.jimmyerc.ftask.project.domain.model.ProjectPomodoros;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/** What the project needs to know about its tasks. Implemented by the task module ({@code TaskProjectProgress}). */
public interface ProjectProgress {

	/** True if any active task of the project has at least one Pomodoro recorded. */
	boolean hasRegisteredPomodoros(UUID projectId);

	/** The Pomodoros of the active tasks of each project. Projects without tasks are left out. */
	Map<UUID, ProjectPomodoros> pomodorosOf(Collection<UUID> projectIds);

}
