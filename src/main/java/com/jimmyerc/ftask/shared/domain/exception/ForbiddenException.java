package com.jimmyerc.ftask.shared.domain.exception;

/** The caller is authenticated but may not do this (403). */
public class ForbiddenException extends DomainException {

	public ForbiddenException(String message) {
		super(message);
	}

}
