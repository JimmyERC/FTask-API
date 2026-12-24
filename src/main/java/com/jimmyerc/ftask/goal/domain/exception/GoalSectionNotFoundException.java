package com.jimmyerc.ftask.goal.domain.exception;

import com.jimmyerc.ftask.shared.domain.exception.ResourceNotFoundException;

/** Also thrown for sections of other users, so their existence is never revealed. */
public class GoalSectionNotFoundException extends ResourceNotFoundException {

	public GoalSectionNotFoundException() {
		super("Goal section not found");
	}

}
