package com.jimmyerc.ftask.task.infrastructure.persistence;

import com.jimmyerc.ftask.task.domain.model.TaskStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface SpringDataTaskRepository extends JpaRepository<TaskJpaEntity, UUID> {

	Optional<TaskJpaEntity> findByIdAndUserIdAndDeletedAtIsNull(UUID id, UUID userId);

	@Query("select t from TaskJpaEntity t where t.projectId = :projectId and t.deletedAt is null "
			+ "and (:status is null or t.status = :status) order by t.createdAt")
	List<TaskJpaEntity> findActiveByProject(@Param("projectId") UUID projectId, @Param("status") TaskStatus status);

	@Query("select t from TaskJpaEntity t where t.userId = :userId and t.deletedAt is null "
			+ "and (:status is null or t.status = :status) order by t.createdAt")
	List<TaskJpaEntity> findActiveByUser(@Param("userId") UUID userId, @Param("status") TaskStatus status);

	boolean existsByProjectIdAndDeletedAtIsNullAndCompletedPomodorosGreaterThan(UUID projectId, int pomodoros);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("update TaskJpaEntity t set t.deletedAt = :now, t.updatedAt = :now "
			+ "where t.projectId = :projectId and t.deletedAt is null")
	void softDeleteByProject(@Param("projectId") UUID projectId, @Param("now") Instant now);

}
