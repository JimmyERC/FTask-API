package com.jimmyerc.ftask.template.presentation;

import static com.jimmyerc.ftask.template.presentation.TaskTemplateRequests.drafts;

import com.jimmyerc.ftask.shared.presentation.CurrentUserId;
import com.jimmyerc.ftask.task.presentation.TaskResponse;
import com.jimmyerc.ftask.template.application.ManageTaskTemplatesUseCase;
import com.jimmyerc.ftask.template.presentation.TaskTemplateRequests.ApplyTemplateRequest;
import com.jimmyerc.ftask.template.presentation.TaskTemplateRequests.CreateTemplateRequest;
import com.jimmyerc.ftask.template.presentation.TaskTemplateRequests.UpdateTemplateRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Task templates", description = "Tasks the user repeats, to add them again at once.")
@RestController
@RequestMapping("/api/v1/task-templates")
class TaskTemplateController {

	private final ManageTaskTemplatesUseCase templates;

	TaskTemplateController(ManageTaskTemplatesUseCase templates) {
		this.templates = templates;
	}

	@Operation(summary = "List my templates with their tasks")
	@GetMapping
	List<TaskTemplateResponse> list(@CurrentUserId UUID userId) {
		return templates.list(userId).stream().map(TaskTemplateResponse::from).toList();
	}

	@Operation(summary = "Create a template")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	TaskTemplateResponse create(@CurrentUserId UUID userId, @Valid @RequestBody CreateTemplateRequest request) {
		return TaskTemplateResponse.from(templates.create(userId, request.name(), drafts(request.tasks())));
	}

	@Operation(summary = "Rename a template or replace its tasks")
	@PatchMapping("/{templateId}")
	TaskTemplateResponse update(@CurrentUserId UUID userId, @PathVariable UUID templateId,
			@Valid @RequestBody UpdateTemplateRequest request) {
		return TaskTemplateResponse.from(templates.update(userId, templateId, request.name(),
				drafts(request.tasks())));
	}

	@Operation(summary = "Delete a template; the tasks it created stay")
	@DeleteMapping("/{templateId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@CurrentUserId UUID userId, @PathVariable UUID templateId) {
		templates.delete(userId, templateId);
	}

	@Operation(summary = "Create the tasks of a template, in a project or without one")
	@PostMapping("/{templateId}/apply")
	@ResponseStatus(HttpStatus.CREATED)
	List<TaskResponse> apply(@CurrentUserId UUID userId, @PathVariable UUID templateId,
			@RequestBody(required = false) ApplyTemplateRequest request) {
		UUID projectId = request == null ? null : request.projectId();
		return templates.apply(userId, templateId, projectId).stream().map(TaskResponse::from).toList();
	}

}
