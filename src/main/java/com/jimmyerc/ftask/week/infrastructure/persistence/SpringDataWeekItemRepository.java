package com.jimmyerc.ftask.week.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface SpringDataWeekItemRepository extends JpaRepository<WeekItemJpaEntity, UUID> {

	Optional<WeekItemJpaEntity> findByIdAndUserId(UUID id, UUID userId);

	List<WeekItemJpaEntity> findAllByUserIdOrderByCategoryAscPositionAscCreatedAtAsc(UUID userId);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from WeekItemJpaEntity i where i.userId = :userId and i.doneAt < :limit")
	void deleteDoneBefore(@Param("userId") UUID userId, @Param("limit") Instant limit);

	/** Copies the completion of the linked projects, and forgets the deleted ones. */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@NativeQuery("""
			UPDATE week_items i
			SET done_at = p.completed_at, project_id = CASE WHEN p.deleted_at IS NULL THEN p.id END
			FROM projects p
			WHERE p.id = i.project_id AND i.user_id = :userId
				AND (i.done_at IS DISTINCT FROM p.completed_at OR p.deleted_at IS NOT NULL)
			""")
	void syncWithProjects(@Param("userId") UUID userId);

	/** Copies the completion of the linked tasks, and forgets the deleted ones. */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@NativeQuery("""
			UPDATE week_items i
			SET done_at = t.completed_at, task_id = CASE WHEN t.deleted_at IS NULL THEN t.id END
			FROM tasks t
			WHERE t.id = i.task_id AND i.user_id = :userId
				AND (i.done_at IS DISTINCT FROM t.completed_at OR t.deleted_at IS NOT NULL)
			""")
	void syncWithTasks(@Param("userId") UUID userId);

}
