package com.jimmyerc.ftask.template.domain.exception;

import com.jimmyerc.ftask.shared.domain.exception.ResourceNotFoundException;

/** Also thrown for templates of other users, so their existence is never revealed. */
public class TaskTemplateNotFoundException extends ResourceNotFoundException {

	public TaskTemplateNotFoundException() {
		super("Task template not found");
	}

}
