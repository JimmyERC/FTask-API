package com.jimmyerc.ftask.goal.presentation;

import com.jimmyerc.ftask.shared.presentation.CurrentUserId;
import com.jimmyerc.ftask.shared.presentation.DatePatch;
import com.jimmyerc.ftask.goal.application.ManageGoalItemsUseCase;
import com.jimmyerc.ftask.goal.application.ManageGoalItemsUseCase.Changes;
import com.jimmyerc.ftask.goal.application.ManageGoalListsUseCase;
import com.jimmyerc.ftask.goal.application.ManageGoalSectionsUseCase;
import com.jimmyerc.ftask.goal.presentation.GoalRequests.CreateGoalItemRequest;
import com.jimmyerc.ftask.goal.presentation.GoalRequests.CreateGoalListRequest;
import com.jimmyerc.ftask.goal.presentation.GoalRequests.CreateGoalSectionRequest;
import com.jimmyerc.ftask.goal.presentation.GoalRequests.UpdateGoalItemRequest;
import com.jimmyerc.ftask.goal.presentation.GoalRequests.UpdateGoalSectionRequest;
import com.jimmyerc.ftask.goal.presentation.GoalResponses.GoalItemResponse;
import com.jimmyerc.ftask.goal.presentation.GoalResponses.GoalListResponse;
import com.jimmyerc.ftask.goal.presentation.GoalResponses.GoalSectionSummary;
import com.jimmyerc.ftask.goal.presentation.GoalResponses.GoalYearResponse;
import com.jimmyerc.ftask.task.presentation.ConversionRequests.ConvertToProjectRequest;
import com.jimmyerc.ftask.task.presentation.ConversionRequests.ConvertToTaskRequest;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Goals", description = "X things I want to do in X year: one list per year, with sections. Past years are read-only.")
@RestController
@RequestMapping("/api/v1")
class GoalController {

	private final ManageGoalListsUseCase lists;
	private final ManageGoalSectionsUseCase sections;
	private final ManageGoalItemsUseCase items;

	GoalController(ManageGoalListsUseCase lists, ManageGoalSectionsUseCase sections, ManageGoalItemsUseCase items) {
		this.lists = lists;
		this.sections = sections;
		this.items = items;
	}

	@Operation(summary = "Create the list of a year, with the recurring items of the previous one")
	@PostMapping("/goal-lists")
	ResponseEntity<GoalListResponse> createList(@CurrentUserId UUID userId,
			@Valid @RequestBody CreateGoalListRequest request) {
		var list = GoalListResponse.from(lists.create(userId, request.year()));
		return ResponseEntity.created(URI.create("/api/v1/goal-lists/" + list.year())).body(list);
	}

	@Operation(summary = "List my years with their progress")
	@GetMapping("/goal-lists")
	List<GoalYearResponse> listYears(@CurrentUserId UUID userId) {
		return lists.list(userId).stream().map(GoalYearResponse::from).toList();
	}

	@Operation(summary = "Get the list of a year with its sections and items")
	@GetMapping("/goal-lists/{year}")
	GoalListResponse getList(@CurrentUserId UUID userId, @PathVariable int year) {
		return GoalListResponse.from(lists.get(userId, year));
	}

	@Operation(summary = "Delete the list of a year and everything in it")
	@DeleteMapping("/goal-lists/{year}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void deleteList(@CurrentUserId UUID userId, @PathVariable int year) {
		lists.delete(userId, year);
	}

	@Operation(summary = "Add a section, or a subsection with parentId")
	@PostMapping("/goal-lists/{year}/sections")
	@ResponseStatus(HttpStatus.CREATED)
	GoalSectionSummary createSection(@CurrentUserId UUID userId, @PathVariable int year,
			@Valid @RequestBody CreateGoalSectionRequest request) {
		return GoalSectionSummary.from(sections.create(userId, year, request.parentId(), request.name(),
				request.icon()));
	}

	@Operation(summary = "Update or reorder a section")
	@PatchMapping("/goal-sections/{sectionId}")
	GoalSectionSummary updateSection(@CurrentUserId UUID userId, @PathVariable UUID sectionId,
			@Valid @RequestBody UpdateGoalSectionRequest request) {
		return GoalSectionSummary.from(sections.update(userId, sectionId, request.name(), request.icon(),
				request.position()));
	}

	@Operation(summary = "Delete a section with its subsections and items")
	@DeleteMapping("/goal-sections/{sectionId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void deleteSection(@CurrentUserId UUID userId, @PathVariable UUID sectionId) {
		sections.delete(userId, sectionId);
	}

	@Operation(summary = "Add an item to a section")
	@PostMapping("/goal-sections/{sectionId}/items")
	@ResponseStatus(HttpStatus.CREATED)
	GoalItemResponse createItem(@CurrentUserId UUID userId, @PathVariable UUID sectionId,
			@Valid @RequestBody CreateGoalItemRequest request) {
		return GoalItemResponse.from(items.create(userId, sectionId, request.title(), request.date(),
				Boolean.TRUE.equals(request.recurring())));
	}

	@Operation(summary = "Update, move, reorder or mark an item")
	@PatchMapping("/goal-items/{itemId}")
	GoalItemResponse updateItem(@CurrentUserId UUID userId, @PathVariable UUID itemId,
			@Valid @RequestBody UpdateGoalItemRequest request) {
		return GoalItemResponse.from(items.update(userId, itemId, new Changes(request.title(),
				DatePatch.parse(request.date()), request.recurring(), request.sectionId(), request.position(),
				request.done())));
	}

	@Operation(summary = "Convert an item into a task of a project")
	@PostMapping("/goal-items/{itemId}/convert-to-task")
	GoalItemResponse convertToTask(@CurrentUserId UUID userId, @PathVariable UUID itemId,
			@Valid @RequestBody ConvertToTaskRequest request) {
		return GoalItemResponse.from(items.convertToTask(userId, itemId, request.projectId(), request.task()));
	}

	@Operation(summary = "Convert an item into a project with its first tasks")
	@PostMapping("/goal-items/{itemId}/convert-to-project")
	GoalItemResponse convertToProject(@CurrentUserId UUID userId, @PathVariable UUID itemId,
			@Valid @RequestBody ConvertToProjectRequest request) {
		return GoalItemResponse.from(items.convertToProject(userId, itemId, request.name(), request.firstTasks()));
	}

	@Operation(summary = "Delete an item")
	@DeleteMapping("/goal-items/{itemId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void deleteItem(@CurrentUserId UUID userId, @PathVariable UUID itemId) {
		items.delete(userId, itemId);
	}

}
