package com.jimmyerc.ftask.project.infrastructure.persistence;

import com.jimmyerc.ftask.project.domain.model.ProjectStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataProjectRepository extends JpaRepository<ProjectJpaEntity, UUID> {

	Optional<ProjectJpaEntity> findByIdAndUserIdAndDeletedAtIsNull(UUID id, UUID userId);

	List<ProjectJpaEntity> findByUserIdAndDeletedAtIsNullOrderByUpdatedAtDesc(UUID userId);

	List<ProjectJpaEntity> findByUserIdAndStatusAndDeletedAtIsNullOrderByUpdatedAtDesc(UUID userId,
			ProjectStatus status);

}
