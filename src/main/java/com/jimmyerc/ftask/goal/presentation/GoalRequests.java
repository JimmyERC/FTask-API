package com.jimmyerc.ftask.goal.presentation;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.UUID;

final class GoalRequests {

	static final int NAME_MAX = 100;
	static final int ICON_MAX = 50;
	static final int TITLE_MAX = 200;

	private static final String NOT_BLANK = ".*\\S.*";
	private static final String NOT_BLANK_MESSAGE = "must not be blank";

	private GoalRequests() {
	}

	record CreateGoalListRequest(@NotNull @Min(2000) @Max(2100) Integer year) {
	}

	/** With {@code parentId}, it is a subsection. */
	record CreateGoalSectionRequest(
			@NotBlank @Size(max = NAME_MAX) String name,
			@Size(max = ICON_MAX) String icon,
			UUID parentId) {
	}

	/** Every field is optional; an empty icon removes it. */
	record UpdateGoalSectionRequest(
			@Size(min = 1, max = NAME_MAX) @Pattern(regexp = NOT_BLANK, message = NOT_BLANK_MESSAGE) String name,
			@Size(max = ICON_MAX) String icon,
			@Min(0) Integer position) {
	}

	/** {@code recurring} defaults to false. */
	record CreateGoalItemRequest(
			@NotBlank @Size(max = TITLE_MAX) String title,
			LocalDate date,
			Boolean recurring) {
	}

	/** Every field is optional; an empty {@code date} removes the date. */
	record UpdateGoalItemRequest(
			@Size(min = 1, max = TITLE_MAX) @Pattern(regexp = NOT_BLANK, message = NOT_BLANK_MESSAGE) String title,
			String date,
			Boolean recurring,
			UUID sectionId,
			@Min(0) Integer position,
			Boolean done) {
	}

}
