package com.jimmyerc.ftask.task.domain.port;

import com.jimmyerc.ftask.project.domain.model.ProjectPomodoros;
import com.jimmyerc.ftask.task.domain.model.Task;
import com.jimmyerc.ftask.task.domain.model.TaskStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Deleted tasks are never returned, and cleared ones are left out of the lists. */
public interface TaskRepository {

	Task save(Task task);

	void saveAll(Collection<Task> tasks);

	Optional<Task> findByIdAndUserId(UUID id, UUID userId);

	/** Until the transaction ends, nobody else can change the task. */
	Optional<Task> findByIdAndUserIdForUpdate(UUID id, UUID userId);

	/** In the order of the user; {@code status} null means every status. */
	List<Task> findAllByProjectId(UUID projectId, TaskStatus status);

	/** Tasks without a project, in the order of the user; {@code status} null means every status. */
	List<Task> findAllWithoutProject(UUID userId, TaskStatus status);

	/** Every task of the user, with or without a project, in creation order; {@code status} null means every status. */
	List<Task> findAllByUserId(UUID userId, TaskStatus status, boolean includeCleared);

	void clearCompletedByProjectId(UUID projectId, Instant now);

	void clearCompletedWithoutProject(UUID userId, Instant now);

	void deleteAllByProjectId(UUID projectId, Instant now);

	boolean anyWithPomodoros(UUID projectId);

	/** Sums by project, with the cleared tasks; projects without tasks are left out. */
	Map<UUID, ProjectPomodoros> sumPomodoros(Collection<UUID> projectIds);

}
