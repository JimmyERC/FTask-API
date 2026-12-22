package com.jimmyerc.ftask.user.domain.exception;

import com.jimmyerc.ftask.shared.domain.exception.ResourceNotFoundException;

public class UserNotFoundException extends ResourceNotFoundException {

	public UserNotFoundException() {
		super("User not found");
	}

}
