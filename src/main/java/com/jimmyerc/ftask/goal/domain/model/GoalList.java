package com.jimmyerc.ftask.goal.domain.model;

import java.time.Instant;
import java.util.UUID;

/** The things a user wants to do in a year. How many they are is counted, not stored. */
public record GoalList(UUID id, UUID userId, int year, Instant createdAt) {

	public static GoalList create(UUID userId, int year, Instant now) {
		return new GoalList(UUID.randomUUID(), userId, year, now);
	}

}
