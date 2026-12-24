package com.jimmyerc.ftask.project.presentation;

import com.jimmyerc.ftask.project.application.ChangeProjectStatusUseCase;
import com.jimmyerc.ftask.project.application.ManageProjectsUseCase;
import com.jimmyerc.ftask.project.domain.model.Project;
import com.jimmyerc.ftask.project.domain.model.ProjectPomodoros;
import com.jimmyerc.ftask.project.domain.model.ProjectStatus;
import com.jimmyerc.ftask.project.presentation.ProjectRequests.CreateProjectRequest;
import com.jimmyerc.ftask.project.presentation.ProjectRequests.UpdateProjectRequest;
import com.jimmyerc.ftask.shared.presentation.CurrentUserId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Projects", description = "Projects start PENDING and move to IN_PROGRESS with their first task in progress.")
@RestController
@RequestMapping("/api/v1/projects")
class ProjectController {

	private final ManageProjectsUseCase projects;
	private final ChangeProjectStatusUseCase projectStatus;

	ProjectController(ManageProjectsUseCase projects, ChangeProjectStatusUseCase projectStatus) {
		this.projects = projects;
		this.projectStatus = projectStatus;
	}

	@Operation(summary = "Create a project")
	@PostMapping
	ResponseEntity<ProjectResponse> create(@CurrentUserId UUID userId,
			@Valid @RequestBody CreateProjectRequest request) {
		var project = response(projects.create(userId, request.name(), request.description()));
		return ResponseEntity.created(URI.create("/api/v1/projects/" + project.id())).body(project);
	}

	@Operation(summary = "List my projects, optionally by status")
	@GetMapping
	List<ProjectResponse> list(@CurrentUserId UUID userId,
			@RequestParam(required = false) ProjectStatus status) {
		List<Project> found = projects.list(userId, status);
		Map<UUID, ProjectPomodoros> pomodoros = projects.pomodorosOf(found.stream().map(Project::getId).toList());
		return found.stream()
				.map(project -> ProjectResponse.from(project,
						pomodoros.getOrDefault(project.getId(), ProjectPomodoros.NONE)))
				.toList();
	}

	@Operation(summary = "Get a project")
	@GetMapping("/{projectId}")
	ProjectResponse get(@CurrentUserId UUID userId, @PathVariable UUID projectId) {
		return response(projects.get(userId, projectId));
	}

	@Operation(summary = "Update a project name or description")
	@PatchMapping("/{projectId}")
	ProjectResponse update(@CurrentUserId UUID userId, @PathVariable UUID projectId,
			@Valid @RequestBody UpdateProjectRequest request) {
		return response(projects.update(userId, projectId, request.name(), request.description()));
	}

	@Operation(summary = "Complete a project and all its tasks")
	@PostMapping("/{projectId}/complete")
	ProjectResponse complete(@CurrentUserId UUID userId, @PathVariable UUID projectId) {
		return response(projectStatus.complete(userId, projectId));
	}

	@Operation(summary = "Reopen a project and restore its tasks")
	@PostMapping("/{projectId}/reopen")
	ProjectResponse reopen(@CurrentUserId UUID userId, @PathVariable UUID projectId) {
		return response(projectStatus.reopen(userId, projectId));
	}

	@Operation(summary = "Delete a project and hide its tasks")
	@DeleteMapping("/{projectId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@CurrentUserId UUID userId, @PathVariable UUID projectId) {
		projects.delete(userId, projectId);
	}

	private ProjectResponse response(Project project) {
		return ProjectResponse.from(project, projects.pomodorosOf(List.of(project.getId()))
				.getOrDefault(project.getId(), ProjectPomodoros.NONE));
	}

}
