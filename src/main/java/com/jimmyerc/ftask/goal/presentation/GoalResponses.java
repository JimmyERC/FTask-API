package com.jimmyerc.ftask.goal.presentation;

import com.jimmyerc.ftask.goal.application.ManageGoalListsUseCase.GoalListView;
import com.jimmyerc.ftask.goal.application.ManageGoalListsUseCase.GoalYearView;
import com.jimmyerc.ftask.goal.domain.model.GoalItem;
import com.jimmyerc.ftask.goal.domain.model.GoalSection;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

final class GoalResponses {

	private GoalResponses() {
	}

	/** A closed year already ended: it is read-only. */
	record GoalYearResponse(int year, int total, int done, boolean closed) {

		static GoalYearResponse from(GoalYearView view) {
			return new GoalYearResponse(view.progress().year(), view.progress().total(), view.progress().done(),
					view.closed());
		}

	}

	/** "{total} things I want to do in {year}": {@code total} counts the items. */
	record GoalListResponse(int year, int total, int done, boolean closed, List<GoalSectionResponse> sections) {

		static GoalListResponse from(GoalListView view) {
			return new GoalListResponse(view.list().year(), view.items().size(),
					(int) view.items().stream().filter(GoalItem::isDone).count(), view.closed(),
					sections(view, null));
		}

		private static List<GoalSectionResponse> sections(GoalListView view, UUID parentId) {
			return view.sections().stream()
					.filter(section -> Objects.equals(section.getParentId(), parentId))
					.map(section -> GoalSectionResponse.from(section,
							view.items().stream()
									.filter(item -> item.getSectionId().equals(section.getId()))
									.map(GoalItemResponse::from)
									.toList(),
							parentId == null ? sections(view, section.getId()) : List.of()))
					.toList();
		}

	}

	record GoalSectionResponse(UUID id, UUID parentId, String name, String icon, int position,
			List<GoalItemResponse> items, List<GoalSectionResponse> subsections) {

		private static GoalSectionResponse from(GoalSection section, List<GoalItemResponse> items,
				List<GoalSectionResponse> subsections) {
			return new GoalSectionResponse(section.getId(), section.getParentId(), section.getName(),
					section.getIcon(), section.getPosition(), items, subsections);
		}

	}

	/** A section on its own, after creating or updating it. */
	record GoalSectionSummary(UUID id, UUID parentId, String name, String icon, int position) {

		static GoalSectionSummary from(GoalSection section) {
			return new GoalSectionSummary(section.getId(), section.getParentId(), section.getName(),
					section.getIcon(), section.getPosition());
		}

	}

	/** {@code projectId} or {@code taskId} is set when the item was converted. */
	record GoalItemResponse(UUID id, UUID sectionId, String title, LocalDate date, boolean recurring, int position,
			boolean done, Instant doneAt, Instant createdAt, UUID projectId, UUID taskId) {

		static GoalItemResponse from(GoalItem item) {
			return new GoalItemResponse(item.getId(), item.getSectionId(), item.getTitle(), item.getDate(),
					item.isRecurring(), item.getPosition(), item.isDone(), item.getDoneAt(), item.getCreatedAt(),
					item.getProjectId(), item.getTaskId());
		}

	}

}
