package com.jimmyerc.ftask.goal.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface SpringDataGoalItemRepository extends JpaRepository<GoalItemJpaEntity, UUID> {

	Optional<GoalItemJpaEntity> findByIdAndUserId(UUID id, UUID userId);

	List<GoalItemJpaEntity> findAllBySectionIdOrderByPositionAscCreatedAtAsc(UUID sectionId);

	@Query("select i from GoalItemJpaEntity i join GoalSectionJpaEntity s on s.id = i.sectionId "
			+ "where s.listId = :listId order by i.position, i.createdAt")
	List<GoalItemJpaEntity> findAllByListId(@Param("listId") UUID listId);

	/** Copies the completion of the linked projects, and forgets the deleted ones. Closed years keep what was done. */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@NativeQuery("""
			UPDATE goal_items i
			SET done_at = CASE WHEN l.year >= :currentYear THEN p.completed_at ELSE i.done_at END,
				project_id = CASE WHEN p.deleted_at IS NULL THEN p.id END
			FROM projects p, goal_sections s, goal_lists l
			WHERE p.id = i.project_id AND i.user_id = :userId AND s.id = i.section_id AND l.id = s.list_id
				AND ((l.year >= :currentYear AND i.done_at IS DISTINCT FROM p.completed_at)
					OR p.deleted_at IS NOT NULL)
			""")
	void syncWithProjects(@Param("userId") UUID userId, @Param("currentYear") int currentYear);

	/** Copies the completion of the linked tasks, and forgets the deleted ones. Closed years keep what was done. */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@NativeQuery("""
			UPDATE goal_items i
			SET done_at = CASE WHEN l.year >= :currentYear THEN t.completed_at ELSE i.done_at END,
				task_id = CASE WHEN t.deleted_at IS NULL THEN t.id END
			FROM tasks t, goal_sections s, goal_lists l
			WHERE t.id = i.task_id AND i.user_id = :userId AND s.id = i.section_id AND l.id = s.list_id
				AND ((l.year >= :currentYear AND i.done_at IS DISTINCT FROM t.completed_at)
					OR t.deleted_at IS NOT NULL)
			""")
	void syncWithTasks(@Param("userId") UUID userId, @Param("currentYear") int currentYear);

}
