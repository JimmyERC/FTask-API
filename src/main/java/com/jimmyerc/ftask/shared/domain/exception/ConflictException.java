package com.jimmyerc.ftask.shared.domain.exception;

/** The request conflicts with the current state, e.g. a duplicate (409). */
public class ConflictException extends DomainException {

	public ConflictException(String message) {
		super(message);
	}

}
