package com.jimmyerc.ftask.task.domain.model;

/** What is needed to create a task. */
public record TaskDraft(String name, String description, int estimatedPomodoros) {

	public TaskDraft {
		name = name.trim();
		description = description == null || description.isBlank() ? null : description.trim();
	}

}
