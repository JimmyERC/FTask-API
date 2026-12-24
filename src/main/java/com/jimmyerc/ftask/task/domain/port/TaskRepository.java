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

/** Deleted tasks are never returned. Lists come in creation order. */
public interface TaskRepository {

	Task save(Task task);

	Optional<Task> findByIdAndUserId(UUID id, UUID userId);

	/** {@code status} null means every status. */
	List<Task> findAllByProjectId(UUID projectId, TaskStatus status);

	/** Tasks of the user without a project; {@code status} null means every status. */
	List<Task> findAllWithoutProject(UUID userId, TaskStatus status);

	/** Every task of the user, with or without a project; {@code status} null means every status. */
	List<Task> findAllByUserId(UUID userId, TaskStatus status);

	void deleteAllByProjectId(UUID projectId, Instant now);

	boolean anyWithPomodoros(UUID projectId);

	/** Sums by project; projects without tasks are left out. */
	Map<UUID, ProjectPomodoros> sumPomodoros(Collection<UUID> projectIds);

}
