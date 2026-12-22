package com.jimmyerc.ftask.task.infrastructure.persistence;

import com.jimmyerc.ftask.task.domain.model.Task;
import com.jimmyerc.ftask.task.domain.model.TaskStatus;
import com.jimmyerc.ftask.task.domain.port.TaskRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class TaskRepositoryAdapter implements TaskRepository {

	private final SpringDataTaskRepository jpa;

	TaskRepositoryAdapter(SpringDataTaskRepository jpa) {
		this.jpa = jpa;
	}

	@Override
	public Task save(Task task) {
		return toDomain(jpa.save(new TaskJpaEntity(task.getId(), task.getProjectId(), task.getUserId(),
				task.getName(), task.getDescription(), task.getEstimatedPomodoros(), task.getCompletedPomodoros(),
				task.getStatus(), task.getCreatedAt(), task.getUpdatedAt(), task.getCompletedAt(),
				task.getStatusBeforeProjectCompletion(), task.getDeletedAt())));
	}

	@Override
	public Optional<Task> findByIdAndUserId(UUID id, UUID userId) {
		return jpa.findByIdAndUserIdAndDeletedAtIsNull(id, userId).map(TaskRepositoryAdapter::toDomain);
	}

	@Override
	public List<Task> findAllByProjectId(UUID projectId, TaskStatus status) {
		return jpa.findActiveByProject(projectId, status).stream().map(TaskRepositoryAdapter::toDomain).toList();
	}

	@Override
	public List<Task> findAllByUserId(UUID userId, TaskStatus status) {
		return jpa.findActiveByUser(userId, status).stream().map(TaskRepositoryAdapter::toDomain).toList();
	}

	@Override
	public void deleteAllByProjectId(UUID projectId, Instant now) {
		jpa.softDeleteByProject(projectId, now);
	}

	@Override
	public boolean anyWithPomodoros(UUID projectId) {
		return jpa.existsByProjectIdAndDeletedAtIsNullAndCompletedPomodorosGreaterThan(projectId, 0);
	}

	private static Task toDomain(TaskJpaEntity entity) {
		return Task.restore(entity.getId(), entity.getProjectId(), entity.getUserId(), entity.getName(),
				entity.getDescription(), entity.getEstimatedPomodoros(), entity.getCompletedPomodoros(),
				entity.getStatus(), entity.getCreatedAt(), entity.getUpdatedAt(), entity.getCompletedAt(),
				entity.getStatusBeforeProjectCompletion(), entity.getDeletedAt());
	}

}
