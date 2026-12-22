package com.jimmyerc.ftask.task.domain.exception;

import com.jimmyerc.ftask.shared.domain.exception.ResourceNotFoundException;

/** Also thrown for tasks of other users, so their existence is never revealed. */
public class TaskNotFoundException extends ResourceNotFoundException {

	public TaskNotFoundException() {
		super("Task not found");
	}

}
