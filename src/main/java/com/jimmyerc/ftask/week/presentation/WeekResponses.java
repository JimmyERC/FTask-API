package com.jimmyerc.ftask.week.presentation;

import com.jimmyerc.ftask.week.application.ManageWeekItemsUseCase.WeekView;
import com.jimmyerc.ftask.week.domain.model.WeekCategory;
import com.jimmyerc.ftask.week.domain.model.WeekItem;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

final class WeekResponses {

	private WeekResponses() {
	}

	/** Monday to Sunday, both included. */
	record WeekResponse(LocalDate from, LocalDate to, List<WeekItemResponse> items) {

		static WeekResponse from(WeekView view) {
			return new WeekResponse(view.week().monday(), view.week().sunday(), view.items().stream()
					.map(item -> WeekItemResponse.from(item, view.week().sawDone(item)))
					.toList());
		}

	}

	/** {@code projectId} or {@code taskId} is set when the item was converted. */
	record WeekItemResponse(UUID id, String title, LocalDate date, WeekCategory category, int position, boolean done,
			Instant doneAt, Instant createdAt, UUID projectId, UUID taskId) {

		static WeekItemResponse from(WeekItem item) {
			return from(item, item.isDone());
		}

		private static WeekItemResponse from(WeekItem item, boolean done) {
			return new WeekItemResponse(item.getId(), item.getTitle(), item.getDate(), item.getCategory(),
					item.getPosition(), done, done ? item.getDoneAt() : null, item.getCreatedAt(),
					item.getProjectId(), item.getTaskId());
		}

	}

}
