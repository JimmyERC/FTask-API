package com.jimmyerc.ftask.task.infrastructure.persistence;

import com.jimmyerc.ftask.project.domain.model.ProjectPomodoros;
import com.jimmyerc.ftask.task.domain.model.Task;
import com.jimmyerc.ftask.task.domain.model.TaskStatus;
import com.jimmyerc.ftask.task.domain.port.TaskRepository;
import com.jimmyerc.ftask.task.infrastructure.persistence.SpringDataTaskRepository.PomodoroSum;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;

@Repository
class TaskRepositoryAdapter implements TaskRepository {

	private final SpringDataTaskRepository jpa;

	TaskRepositoryAdapter(SpringDataTaskRepository jpa) {
		this.jpa = jpa;
	}

	@Override
	public Task save(Task task) {
		return toDomain(jpa.save(toEntity(task)));
	}

	@Override
	public void saveAll(Collection<Task> tasks) {
		jpa.saveAll(tasks.stream().map(TaskRepositoryAdapter::toEntity).toList());
	}

	@Override
	public Optional<Task> findByIdAndUserId(UUID id, UUID userId) {
		return jpa.findByIdAndUserIdAndDeletedAtIsNull(id, userId).map(TaskRepositoryAdapter::toDomain);
	}

	@Override
	public Optional<Task> findByIdAndUserIdForUpdate(UUID id, UUID userId) {
		return jpa.findForUpdate(id, userId).map(TaskRepositoryAdapter::toDomain);
	}

	@Override
	public List<Task> findAllByProjectId(UUID projectId, TaskStatus status) {
		return jpa.findActiveByProject(projectId, status).stream().map(TaskRepositoryAdapter::toDomain).toList();
	}

	@Override
	public List<Task> findAllWithoutProject(UUID userId, TaskStatus status) {
		return jpa.findActiveWithoutProject(userId, status).stream().map(TaskRepositoryAdapter::toDomain).toList();
	}

	@Override
	public List<Task> findAllByUserId(UUID userId, TaskStatus status, boolean includeCleared) {
		return jpa.findActiveByUser(userId, status, includeCleared).stream().map(TaskRepositoryAdapter::toDomain)
				.toList();
	}

	@Override
	public void clearCompletedByProjectId(UUID projectId, Instant now) {
		jpa.clearCompletedByProject(projectId, now);
	}

	@Override
	public void clearCompletedWithoutProject(UUID userId, Instant now) {
		jpa.clearCompletedWithoutProject(userId, now);
	}

	@Override
	public void deleteAllByProjectId(UUID projectId, Instant now) {
		jpa.softDeleteByProject(projectId, now);
	}

	@Override
	public boolean anyWithPomodoros(UUID projectId) {
		return jpa.existsByProjectIdAndDeletedAtIsNullAndCompletedPomodorosGreaterThan(projectId, 0);
	}

	@Override
	public Map<UUID, ProjectPomodoros> sumPomodoros(Collection<UUID> projectIds) {
		return jpa.sumPomodoros(projectIds).stream().collect(Collectors.toMap(PomodoroSum::getProjectId,
				sum -> new ProjectPomodoros((int) sum.getEstimated(), (int) sum.getCompleted())));
	}

	private static TaskJpaEntity toEntity(Task task) {
		return new TaskJpaEntity(task.getId(), task.getProjectId(), task.getUserId(), task.getName(),
				task.getDescription(), task.getEstimatedPomodoros(), task.getCompletedPomodoros(), task.getStatus(),
				task.getPosition(), task.getCreatedAt(), task.getUpdatedAt(), task.getCompletedAt(),
				task.getStatusBeforeProjectCompletion(), task.getClearedAt(), task.getDeletedAt());
	}

	private static Task toDomain(TaskJpaEntity entity) {
		return Task.restore(entity.getId(), entity.getProjectId(), entity.getUserId(), entity.getName(),
				entity.getDescription(), entity.getEstimatedPomodoros(), entity.getCompletedPomodoros(),
				entity.getStatus(), entity.getPosition(), entity.getCreatedAt(), entity.getUpdatedAt(),
				entity.getCompletedAt(), entity.getStatusBeforeProjectCompletion(), entity.getClearedAt(),
				entity.getDeletedAt());
	}

}
