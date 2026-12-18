package com.jimmyerc.ftask.shared.domain.port;

public interface EmailSender {

	/**
	 * Sends a plain-text email.
	 *
	 * @throws com.jimmyerc.ftask.shared.domain.exception.ServiceUnavailableException if delivery fails
	 */
	void send(EmailMessage message);

	record EmailMessage(String to, String subject, String body) {
	}

}
