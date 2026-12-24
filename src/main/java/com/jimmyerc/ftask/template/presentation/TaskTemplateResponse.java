package com.jimmyerc.ftask.template.presentation;

import com.jimmyerc.ftask.task.domain.model.TaskDraft;
import com.jimmyerc.ftask.template.domain.model.TaskTemplate;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

record TaskTemplateResponse(UUID id, String name, List<TaskDraft> tasks, Instant createdAt) {

	static TaskTemplateResponse from(TaskTemplate template) {
		return new TaskTemplateResponse(template.id(), template.name(), template.tasks(), template.createdAt());
	}

}
