package com.jimmyerc.ftask.task.presentation;

import com.jimmyerc.ftask.shared.presentation.CurrentUserId;
import com.jimmyerc.ftask.task.application.ChangeTaskStatusUseCase;
import com.jimmyerc.ftask.task.application.ManageTasksUseCase;
import com.jimmyerc.ftask.task.domain.model.TaskStatus;
import com.jimmyerc.ftask.task.presentation.TaskRequests.CreateTaskRequest;
import com.jimmyerc.ftask.task.presentation.TaskRequests.UpdateTaskRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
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

@Tag(name = "Tasks", description = "Tasks belong to a project, or to none.")
@RestController
@RequestMapping("/api/v1")
class TaskController {

	private final ManageTasksUseCase tasks;
	private final ChangeTaskStatusUseCase taskStatus;

	TaskController(ManageTasksUseCase tasks, ChangeTaskStatusUseCase taskStatus) {
		this.tasks = tasks;
		this.taskStatus = taskStatus;
	}

	@Operation(summary = "Create a task (reopens a completed project)")
	@PostMapping("/projects/{projectId}/tasks")
	ResponseEntity<TaskResponse> create(@CurrentUserId UUID userId, @PathVariable UUID projectId,
			@Valid @RequestBody CreateTaskRequest request) {
		return created(userId, projectId, request);
	}

	@Operation(summary = "Create a task without a project")
	@PostMapping("/tasks")
	ResponseEntity<TaskResponse> createWithoutProject(@CurrentUserId UUID userId,
			@Valid @RequestBody CreateTaskRequest request) {
		return created(userId, null, request);
	}

	@Operation(summary = "List the tasks of a project")
	@GetMapping("/projects/{projectId}/tasks")
	List<TaskResponse> listByProject(@CurrentUserId UUID userId, @PathVariable UUID projectId,
			@RequestParam(required = false) TaskStatus status) {
		return tasks.listByProject(userId, projectId, status).stream().map(TaskResponse::from).toList();
	}

	@Operation(summary = "List all my tasks, or only those without a project")
	@GetMapping("/tasks")
	List<TaskResponse> listAll(@CurrentUserId UUID userId, @RequestParam(required = false) TaskStatus status,
			@RequestParam(defaultValue = "false") boolean withoutProject,
			@RequestParam(defaultValue = "false") boolean includeCleared) {
		var found = withoutProject
				? tasks.listWithoutProject(userId, status)
				: tasks.listAll(userId, status, includeCleared);
		return found.stream().map(TaskResponse::from).toList();
	}

	@Operation(summary = "Take the completed tasks of a project out of the lists, keeping the metrics")
	@PostMapping("/projects/{projectId}/tasks/clear-completed")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void clearCompleted(@CurrentUserId UUID userId, @PathVariable UUID projectId) {
		tasks.clearCompleted(userId, projectId);
	}

	@Operation(summary = "Take the completed tasks without a project out of the lists, keeping the metrics")
	@PostMapping("/tasks/clear-completed")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void clearCompletedWithoutProject(@CurrentUserId UUID userId) {
		tasks.clearCompleted(userId, null);
	}

	@Operation(summary = "Get a task")
	@GetMapping("/tasks/{taskId}")
	TaskResponse get(@CurrentUserId UUID userId, @PathVariable UUID taskId) {
		return TaskResponse.from(tasks.get(userId, taskId));
	}

	@Operation(summary = "Update a task, or move it to another position")
	@PatchMapping("/tasks/{taskId}")
	TaskResponse update(@CurrentUserId UUID userId, @PathVariable UUID taskId,
			@Valid @RequestBody UpdateTaskRequest request) {
		return TaskResponse.from(tasks.update(userId, taskId, request.name(), request.description(),
				request.estimatedPomodoros(), request.position()));
	}

	@Operation(summary = "Complete a task")
	@PostMapping("/tasks/{taskId}/complete")
	TaskResponse complete(@CurrentUserId UUID userId, @PathVariable UUID taskId) {
		return TaskResponse.from(taskStatus.complete(userId, taskId));
	}

	@Operation(summary = "Reopen a task")
	@PostMapping("/tasks/{taskId}/reopen")
	TaskResponse reopen(@CurrentUserId UUID userId, @PathVariable UUID taskId) {
		return TaskResponse.from(taskStatus.reopen(userId, taskId));
	}

	@Operation(summary = "Delete a task")
	@DeleteMapping("/tasks/{taskId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@CurrentUserId UUID userId, @PathVariable UUID taskId) {
		tasks.delete(userId, taskId);
	}

	private ResponseEntity<TaskResponse> created(UUID userId, UUID projectId, CreateTaskRequest request) {
		int estimate = request.estimatedPomodoros() == null ? 1 : request.estimatedPomodoros();
		var task = TaskResponse.from(tasks.create(userId, projectId, request.name(), request.description(), estimate));
		return ResponseEntity.created(URI.create("/api/v1/tasks/" + task.id())).body(task);
	}

}
