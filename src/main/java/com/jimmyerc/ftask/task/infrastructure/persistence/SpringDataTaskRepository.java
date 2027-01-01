package com.jimmyerc.ftask.task.infrastructure.persistence;

import com.jimmyerc.ftask.task.domain.model.TaskStatus;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface SpringDataTaskRepository extends JpaRepository<TaskJpaEntity, UUID> {

	Optional<TaskJpaEntity> findByIdAndUserIdAndDeletedAtIsNull(UUID id, UUID userId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select t from TaskJpaEntity t where t.id = :id and t.userId = :userId and t.deletedAt is null")
	Optional<TaskJpaEntity> findForUpdate(@Param("id") UUID id, @Param("userId") UUID userId);

	@Query("select t from TaskJpaEntity t where t.projectId = :projectId and t.deletedAt is null "
			+ "and t.clearedAt is null and (:status is null or t.status = :status) order by t.position, t.createdAt")
	List<TaskJpaEntity> findActiveByProject(@Param("projectId") UUID projectId, @Param("status") TaskStatus status);

	@Query("select t from TaskJpaEntity t where t.userId = :userId and t.projectId is null and t.deletedAt is null "
			+ "and t.clearedAt is null and (:status is null or t.status = :status) order by t.position, t.createdAt")
	List<TaskJpaEntity> findActiveWithoutProject(@Param("userId") UUID userId, @Param("status") TaskStatus status);

	@Query("select t from TaskJpaEntity t where t.userId = :userId and t.deletedAt is null "
			+ "and (:includeCleared = true or t.clearedAt is null) "
			+ "and (:status is null or t.status = :status) order by t.createdAt")
	List<TaskJpaEntity> findActiveByUser(@Param("userId") UUID userId, @Param("status") TaskStatus status,
			@Param("includeCleared") boolean includeCleared);

	boolean existsByProjectIdAndDeletedAtIsNullAndCompletedPomodorosGreaterThan(UUID projectId, int pomodoros);

	@Query("select t.projectId as projectId, sum(t.estimatedPomodoros) as estimated, "
			+ "sum(t.completedPomodoros) as completed from TaskJpaEntity t "
			+ "where t.projectId in :projectIds and t.deletedAt is null group by t.projectId")
	List<PomodoroSum> sumPomodoros(@Param("projectIds") Collection<UUID> projectIds);

	interface PomodoroSum {

		UUID getProjectId();

		long getEstimated();

		long getCompleted();

	}

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("update TaskJpaEntity t set t.clearedAt = :now, t.updatedAt = :now where t.projectId = :projectId "
			+ "and t.status = com.jimmyerc.ftask.task.domain.model.TaskStatus.COMPLETED "
			+ "and t.clearedAt is null and t.deletedAt is null")
	void clearCompletedByProject(@Param("projectId") UUID projectId, @Param("now") Instant now);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("update TaskJpaEntity t set t.clearedAt = :now, t.updatedAt = :now where t.userId = :userId "
			+ "and t.projectId is null and t.status = com.jimmyerc.ftask.task.domain.model.TaskStatus.COMPLETED "
			+ "and t.clearedAt is null and t.deletedAt is null")
	void clearCompletedWithoutProject(@Param("userId") UUID userId, @Param("now") Instant now);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("update TaskJpaEntity t set t.deletedAt = :now, t.updatedAt = :now "
			+ "where t.projectId = :projectId and t.deletedAt is null")
	void softDeleteByProject(@Param("projectId") UUID projectId, @Param("now") Instant now);

}
