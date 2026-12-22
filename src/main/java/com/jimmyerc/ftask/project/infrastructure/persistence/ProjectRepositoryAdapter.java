package com.jimmyerc.ftask.project.infrastructure.persistence;

import com.jimmyerc.ftask.project.domain.model.Project;
import com.jimmyerc.ftask.project.domain.model.ProjectStatus;
import com.jimmyerc.ftask.project.domain.port.ProjectRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class ProjectRepositoryAdapter implements ProjectRepository {

	private final SpringDataProjectRepository jpa;

	ProjectRepositoryAdapter(SpringDataProjectRepository jpa) {
		this.jpa = jpa;
	}

	@Override
	public Project save(Project project) {
		return toDomain(jpa.save(new ProjectJpaEntity(project.getId(), project.getUserId(), project.getName(),
				project.getDescription(), project.getStatus(), project.getCreatedAt(), project.getUpdatedAt(),
				project.getCompletedAt(), project.getDeletedAt())));
	}

	@Override
	public Optional<Project> findByIdAndUserId(UUID id, UUID userId) {
		return jpa.findByIdAndUserIdAndDeletedAtIsNull(id, userId).map(ProjectRepositoryAdapter::toDomain);
	}

	@Override
	public List<Project> findAllByUserId(UUID userId, ProjectStatus status) {
		List<ProjectJpaEntity> entities = status == null
				? jpa.findByUserIdAndDeletedAtIsNullOrderByUpdatedAtDesc(userId)
				: jpa.findByUserIdAndStatusAndDeletedAtIsNullOrderByUpdatedAtDesc(userId, status);
		return entities.stream().map(ProjectRepositoryAdapter::toDomain).toList();
	}

	private static Project toDomain(ProjectJpaEntity entity) {
		return Project.restore(entity.getId(), entity.getUserId(), entity.getName(), entity.getDescription(),
				entity.getStatus(), entity.getCreatedAt(), entity.getUpdatedAt(), entity.getCompletedAt(),
				entity.getDeletedAt());
	}

}
