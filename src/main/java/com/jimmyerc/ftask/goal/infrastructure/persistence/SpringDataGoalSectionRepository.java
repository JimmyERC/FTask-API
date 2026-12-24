package com.jimmyerc.ftask.goal.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataGoalSectionRepository extends JpaRepository<GoalSectionJpaEntity, UUID> {

	Optional<GoalSectionJpaEntity> findByIdAndUserId(UUID id, UUID userId);

	List<GoalSectionJpaEntity> findAllByListIdOrderByPositionAscCreatedAtAsc(UUID listId);

}
