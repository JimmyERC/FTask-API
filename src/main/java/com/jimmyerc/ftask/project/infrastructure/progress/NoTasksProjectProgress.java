package com.jimmyerc.ftask.project.infrastructure.progress;

import com.jimmyerc.ftask.project.domain.port.ProjectProgress;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Temporary: tasks do not exist yet (#14), so no project has Pomodoros.
 * The task module replaces this adapter with the real query.
 */
@Component
class NoTasksProjectProgress implements ProjectProgress {

	@Override
	public boolean hasRegisteredPomodoros(UUID projectId) {
		return false;
	}

}
