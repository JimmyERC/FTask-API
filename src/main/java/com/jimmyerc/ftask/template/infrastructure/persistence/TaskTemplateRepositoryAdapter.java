package com.jimmyerc.ftask.template.infrastructure.persistence;

import com.jimmyerc.ftask.task.domain.model.TaskDraft;
import com.jimmyerc.ftask.template.domain.model.TaskTemplate;
import com.jimmyerc.ftask.template.domain.port.TaskTemplateRepository;
import com.jimmyerc.ftask.template.infrastructure.persistence.TaskTemplateJpaEntity.TemplateTask;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class TaskTemplateRepositoryAdapter implements TaskTemplateRepository {

	private final SpringDataTaskTemplateRepository jpa;

	TaskTemplateRepositoryAdapter(SpringDataTaskTemplateRepository jpa) {
		this.jpa = jpa;
	}

	@Override
	public TaskTemplate save(TaskTemplate template) {
		List<TemplateTask> tasks = template.tasks().stream()
				.map(task -> new TemplateTask(task.name(), task.description(), task.estimatedPomodoros()))
				.toList();
		jpa.save(new TaskTemplateJpaEntity(template.id(), template.userId(), template.name(), tasks,
				template.createdAt()));
		return template;
	}

	@Override
	public Optional<TaskTemplate> findByIdAndUserId(UUID id, UUID userId) {
		return jpa.findByIdAndUserId(id, userId).map(TaskTemplateRepositoryAdapter::toDomain);
	}

	@Override
	public List<TaskTemplate> findAllByUserId(UUID userId) {
		return jpa.findAllByUserIdOrderByCreatedAt(userId).stream().map(TaskTemplateRepositoryAdapter::toDomain)
				.toList();
	}

	@Override
	public void delete(UUID id) {
		jpa.deleteById(id);
	}

	private static TaskTemplate toDomain(TaskTemplateJpaEntity entity) {
		List<TaskDraft> tasks = entity.getTasks().stream()
				.map(task -> new TaskDraft(task.getName(), task.getDescription(), task.getEstimatedPomodoros()))
				.toList();
		return new TaskTemplate(entity.getId(), entity.getUserId(), entity.getName(), tasks, entity.getCreatedAt());
	}

}
