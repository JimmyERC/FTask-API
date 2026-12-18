package com.jimmyerc.ftask.shared.domain.exception;

/** The caller must wait before repeating the request (429). */
public class TooManyRequestsException extends DomainException {

	public TooManyRequestsException(String message) {
		super(message);
	}

}
