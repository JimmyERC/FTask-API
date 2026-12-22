package com.jimmyerc.ftask.shared.domain.exception;

/** The caller could not be authenticated (401). */
public class UnauthorizedException extends DomainException {

	public UnauthorizedException(String message) {
		super(message);
	}

}
