package com.jimmyerc.ftask.shared.domain.exception;

/** An external service (mail, storage) failed (503). */
public class ServiceUnavailableException extends DomainException {

	public ServiceUnavailableException(String message) {
		super(message);
	}

}
