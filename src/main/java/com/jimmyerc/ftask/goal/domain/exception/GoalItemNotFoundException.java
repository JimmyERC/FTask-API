package com.jimmyerc.ftask.goal.domain.exception;

import com.jimmyerc.ftask.shared.domain.exception.ResourceNotFoundException;

/** Also thrown for items of other users, so their existence is never revealed. */
public class GoalItemNotFoundException extends ResourceNotFoundException {

	public GoalItemNotFoundException() {
		super("Goal item not found");
	}

}
