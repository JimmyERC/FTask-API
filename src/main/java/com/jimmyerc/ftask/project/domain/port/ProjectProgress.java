package com.jimmyerc.ftask.project.domain.port;

import java.util.UUID;

/** What the project needs to know about its tasks. Implemented by the task module ({@code TaskProjectProgress}). */
public interface ProjectProgress {

	/** True if any active task of the project has at least one Pomodoro recorded. */
	boolean hasRegisteredPomodoros(UUID projectId);

}
