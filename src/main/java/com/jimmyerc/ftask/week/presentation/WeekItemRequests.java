package com.jimmyerc.ftask.week.presentation;

import com.jimmyerc.ftask.week.domain.model.WeekCategory;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

final class WeekItemRequests {

	static final int TITLE_MAX = 200;

	private WeekItemRequests() {
	}

	/** {@code category} defaults to {@code GENERAL}. */
	record CreateWeekItemRequest(
			@NotBlank @Size(max = TITLE_MAX) String title,
			LocalDate date,
			WeekCategory category) {
	}

	/** Every field is optional; an empty {@code date} removes the date. */
	record UpdateWeekItemRequest(
			@Size(min = 1, max = TITLE_MAX) @Pattern(regexp = ".*\\S.*", message = "must not be blank") String title,
			String date,
			WeekCategory category,
			@Min(0) Integer position,
			Boolean done) {
	}

}
