package com.jimmyerc.ftask.shared.presentation;

import com.jimmyerc.ftask.shared.domain.exception.InvalidRequestException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Optional;

/** An optional date in a PATCH body: not sent, empty to remove it, or {@code yyyy-MM-dd}. */
public final class DatePatch {

	private DatePatch() {
	}

	/** Null: no change. Empty: remove the date. */
	public static Optional<LocalDate> parse(String value) {
		if (value == null) {
			return null;
		}
		if (value.isBlank()) {
			return Optional.empty();
		}
		try {
			return Optional.of(LocalDate.parse(value));
		} catch (DateTimeParseException ex) {
			throw new InvalidRequestException("The date must be yyyy-MM-dd, or empty to remove it");
		}
	}

}
