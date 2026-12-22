package com.jimmyerc.ftask.user.presentation;

/** Shared by registration and password change. BCrypt ignores everything past 72 bytes. */
final class PasswordRules {

	static final int MIN_LENGTH = 8;
	static final int MAX_LENGTH = 72;
	static final String MESSAGE = "must be between 8 and 72 characters";

	private PasswordRules() {
	}

}
