package com.jimmyerc.ftask.goal.domain.exception;

import com.jimmyerc.ftask.shared.domain.exception.ResourceNotFoundException;

/** Also thrown for lists of other users, so their existence is never revealed. */
public class GoalListNotFoundException extends ResourceNotFoundException {

	public GoalListNotFoundException() {
		super("Goal list not found");
	}

}
