package com.jimmyerc.ftask.template.application;

import com.jimmyerc.ftask.task.application.ManageTasksUseCase;
import com.jimmyerc.ftask.task.domain.model.Task;
import com.jimmyerc.ftask.task.domain.model.TaskDraft;
import com.jimmyerc.ftask.template.domain.exception.TaskTemplateNotFoundException;
import com.jimmyerc.ftask.template.domain.model.TaskTemplate;
import com.jimmyerc.ftask.template.domain.port.TaskTemplateRepository;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The templates of one user. The tasks they create are independent: later changes never reach them. */
@Service
public class ManageTaskTemplatesUseCase {

	private final TaskTemplateRepository templates;
	private final ManageTasksUseCase tasks;
	private final Clock clock;

	public ManageTaskTemplatesUseCase(TaskTemplateRepository templates, ManageTasksUseCase tasks, Clock clock) {
		this.templates = templates;
		this.tasks = tasks;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	public List<TaskTemplate> list(UUID userId) {
		return templates.findAllByUserId(userId);
	}

	@Transactional
	public TaskTemplate create(UUID userId, String name, List<TaskDraft> tasks) {
		return templates.save(TaskTemplate.create(userId, name, tasks, clock.instant()));
	}

	/** Partial update: null fields do not change, and the tasks are replaced as a whole. */
	@Transactional
	public TaskTemplate update(UUID userId, UUID templateId, String name, List<TaskDraft> tasks) {
		return templates.save(find(userId, templateId).with(name, tasks));
	}

	@Transactional
	public void delete(UUID userId, UUID templateId) {
		templates.delete(find(userId, templateId).id());
	}

	/**
	 * Adds the tasks of the template after the existing ones.
	 *
	 * @param projectId null to create them without a project
	 */
	@Transactional
	public List<Task> apply(UUID userId, UUID templateId, UUID projectId) {
		return tasks.createAll(userId, projectId, find(userId, templateId).tasks());
	}

	private TaskTemplate find(UUID userId, UUID templateId) {
		return templates.findByIdAndUserId(templateId, userId).orElseThrow(TaskTemplateNotFoundException::new);
	}

}
