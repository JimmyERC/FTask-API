package com.jimmyerc.ftask.project.domain.port;

import com.jimmyerc.ftask.project.domain.model.Project;
import com.jimmyerc.ftask.project.domain.model.ProjectStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Deleted projects are never returned. */
public interface ProjectRepository {

	Project save(Project project);

	Optional<Project> findByIdAndUserId(UUID id, UUID userId);

	/** Most recently updated first; {@code status} null means every status. */
	List<Project> findAllByUserId(UUID userId, ProjectStatus status);

}
