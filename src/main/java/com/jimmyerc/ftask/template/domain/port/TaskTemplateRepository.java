package com.jimmyerc.ftask.template.domain.port;

import com.jimmyerc.ftask.template.domain.model.TaskTemplate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TaskTemplateRepository {

	TaskTemplate save(TaskTemplate template);

	Optional<TaskTemplate> findByIdAndUserId(UUID id, UUID userId);

	/** In creation order. */
	List<TaskTemplate> findAllByUserId(UUID userId);

	void delete(UUID id);

}
