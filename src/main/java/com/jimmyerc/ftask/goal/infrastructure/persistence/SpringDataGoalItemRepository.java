package com.jimmyerc.ftask.goal.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface SpringDataGoalItemRepository extends JpaRepository<GoalItemJpaEntity, UUID> {

	Optional<GoalItemJpaEntity> findByIdAndUserId(UUID id, UUID userId);

	List<GoalItemJpaEntity> findAllBySectionIdOrderByPositionAscCreatedAtAsc(UUID sectionId);

	@Query("select i from GoalItemJpaEntity i join GoalSectionJpaEntity s on s.id = i.sectionId "
			+ "where s.listId = :listId order by i.position, i.createdAt")
	List<GoalItemJpaEntity> findAllByListId(@Param("listId") UUID listId);

}
