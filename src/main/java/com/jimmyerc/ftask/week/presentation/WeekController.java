package com.jimmyerc.ftask.week.presentation;

import com.jimmyerc.ftask.shared.presentation.CurrentUserId;
import com.jimmyerc.ftask.shared.presentation.DatePatch;
import com.jimmyerc.ftask.task.presentation.ConversionRequests.ConvertToProjectRequest;
import com.jimmyerc.ftask.task.presentation.ConversionRequests.ConvertToTaskRequest;
import com.jimmyerc.ftask.week.application.ManageWeekItemsUseCase;
import com.jimmyerc.ftask.week.application.ManageWeekItemsUseCase.Changes;
import com.jimmyerc.ftask.week.domain.model.WeekCategory;
import com.jimmyerc.ftask.week.presentation.WeekItemRequests.CreateWeekItemRequest;
import com.jimmyerc.ftask.week.presentation.WeekItemRequests.UpdateWeekItemRequest;
import com.jimmyerc.ftask.week.presentation.WeekResponses.WeekItemResponse;
import com.jimmyerc.ftask.week.presentation.WeekResponses.WeekResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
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

@Tag(name = "Week", description = "To-dos of the week. Done ones leave on Sunday at midnight; the rest stay.")
@RestController
@RequestMapping("/api/v1/week/items")
class WeekController {

	enum WeekSelector {
		CURRENT,
		PREVIOUS
	}

	private final ManageWeekItemsUseCase week;

	WeekController(ManageWeekItemsUseCase week) {
		this.week = week;
	}

	@Operation(summary = "Get the current week, or the previous one as it ended")
	@GetMapping
	WeekResponse get(@CurrentUserId UUID userId,
			@RequestParam(name = "week", defaultValue = "CURRENT") WeekSelector selector) {
		return WeekResponse.from(week.view(userId, selector == WeekSelector.PREVIOUS));
	}

	@Operation(summary = "Add an item to the week")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	WeekItemResponse create(@CurrentUserId UUID userId, @Valid @RequestBody CreateWeekItemRequest request) {
		WeekCategory category = request.category() == null ? WeekCategory.GENERAL : request.category();
		return WeekItemResponse.from(week.create(userId, request.title(), request.date(), category));
	}

	@Operation(summary = "Update, classify, reorder or mark an item")
	@PatchMapping("/{itemId}")
	WeekItemResponse update(@CurrentUserId UUID userId, @PathVariable UUID itemId,
			@Valid @RequestBody UpdateWeekItemRequest request) {
		return WeekItemResponse.from(week.update(userId, itemId, new Changes(request.title(), DatePatch.parse(request.date()),
				request.category(), request.position(), request.done())));
	}

	@Operation(summary = "Convert an item into a task of a project")
	@PostMapping("/{itemId}/convert-to-task")
	WeekItemResponse convertToTask(@CurrentUserId UUID userId, @PathVariable UUID itemId,
			@Valid @RequestBody ConvertToTaskRequest request) {
		return WeekItemResponse.from(week.convertToTask(userId, itemId, request.projectId(), request.task()));
	}

	@Operation(summary = "Convert an item into a project with its first tasks")
	@PostMapping("/{itemId}/convert-to-project")
	WeekItemResponse convertToProject(@CurrentUserId UUID userId, @PathVariable UUID itemId,
			@Valid @RequestBody ConvertToProjectRequest request) {
		return WeekItemResponse.from(week.convertToProject(userId, itemId, request.name(), request.firstTasks()));
	}

	@Operation(summary = "Delete an item")
	@DeleteMapping("/{itemId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@CurrentUserId UUID userId, @PathVariable UUID itemId) {
		week.delete(userId, itemId);
	}

}
