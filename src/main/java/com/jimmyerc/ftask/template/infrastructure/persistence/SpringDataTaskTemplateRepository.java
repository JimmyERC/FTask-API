package com.jimmyerc.ftask.template.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataTaskTemplateRepository extends JpaRepository<TaskTemplateJpaEntity, UUID> {

	@EntityGraph(attributePaths = "tasks")
	Optional<TaskTemplateJpaEntity> findByIdAndUserId(UUID id, UUID userId);

	@EntityGraph(attributePaths = "tasks")
	List<TaskTemplateJpaEntity> findAllByUserIdOrderByCreatedAt(UUID userId);

}
