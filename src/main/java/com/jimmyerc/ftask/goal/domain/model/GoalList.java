package com.jimmyerc.ftask.goal.domain.model;

import com.jimmyerc.ftask.shared.domain.exception.ConflictException;
import java.time.Instant;
import java.util.UUID;

/**
 * The things a user wants to do in a year. How many they are is counted, not stored. When the year
 * ends the list is closed: it stays as it was, as history.
 */
public record GoalList(UUID id, UUID userId, int year, Instant createdAt) {

	public static GoalList create(UUID userId, int year, Instant now) {
		return new GoalList(UUID.randomUUID(), userId, year, now);
	}

	/** @param currentYear the year it is now for the user */
	public boolean isClosed(int currentYear) {
		return year < currentYear;
	}

	public void requireOpen(int currentYear) {
		if (isClosed(currentYear)) {
			throw new ConflictException("The list of " + year + " is closed: that year already ended");
		}
	}

}
