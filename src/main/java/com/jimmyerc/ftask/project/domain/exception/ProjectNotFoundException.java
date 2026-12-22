package com.jimmyerc.ftask.project.domain.exception;

import com.jimmyerc.ftask.shared.domain.exception.ResourceNotFoundException;

/** Also thrown for projects of other users, so their existence is never revealed. */
public class ProjectNotFoundException extends ResourceNotFoundException {

	public ProjectNotFoundException() {
		super("Project not found");
	}

}
