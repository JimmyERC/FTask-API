package com.jimmyerc.ftask.week.domain.exception;

import com.jimmyerc.ftask.shared.domain.exception.ResourceNotFoundException;

/** Also thrown for items of other users, so their existence is never revealed. */
public class WeekItemNotFoundException extends ResourceNotFoundException {

	public WeekItemNotFoundException() {
		super("Week item not found");
	}

}
