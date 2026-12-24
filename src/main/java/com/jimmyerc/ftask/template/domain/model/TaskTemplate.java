package com.jimmyerc.ftask.template.domain.model;

import com.jimmyerc.ftask.shared.domain.exception.InvalidRequestException;
import com.jimmyerc.ftask.task.domain.model.TaskDraft;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Tasks the user repeats, saved in order to add them again at once. */
public record TaskTemplate(UUID id, UUID userId, String name, List<TaskDraft> tasks, Instant createdAt) {

	public TaskTemplate {
		if (tasks.isEmpty()) {
			throw new InvalidRequestException("A template needs at least one task");
		}
		name = name.trim();
		tasks = List.copyOf(tasks);
	}

	public static TaskTemplate create(UUID userId, String name, List<TaskDraft> tasks, Instant now) {
		return new TaskTemplate(UUID.randomUUID(), userId, name, tasks, now);
	}

	/** Null values do not change; the tasks are replaced as a whole. */
	public TaskTemplate with(String name, List<TaskDraft> tasks) {
		return new TaskTemplate(id, userId, name == null ? this.name : name, tasks == null ? this.tasks : tasks,
				createdAt);
	}

}
