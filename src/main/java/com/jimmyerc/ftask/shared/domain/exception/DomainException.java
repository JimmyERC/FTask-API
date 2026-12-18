package com.jimmyerc.ftask.shared.domain.exception;

/**
 * Base class of the business errors. Each subclass maps to one HTTP status
 * in {@code GlobalExceptionHandler}, so the domain never depends on the web layer.
 */
public abstract class DomainException extends RuntimeException {

	protected DomainException(String message) {
		super(message);
	}

}
