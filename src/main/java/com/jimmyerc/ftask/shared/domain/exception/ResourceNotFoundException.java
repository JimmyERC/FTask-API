package com.jimmyerc.ftask.shared.domain.exception;

/** The requested resource does not exist (404). */
public class ResourceNotFoundException extends DomainException {

	public ResourceNotFoundException(String message) {
		super(message);
	}

}
