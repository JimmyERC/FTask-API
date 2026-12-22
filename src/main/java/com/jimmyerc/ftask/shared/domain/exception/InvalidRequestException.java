package com.jimmyerc.ftask.shared.domain.exception;

/** The request is valid JSON but breaks a business rule (400). */
public class InvalidRequestException extends DomainException {

	public InvalidRequestException(String message) {
		super(message);
	}

}
