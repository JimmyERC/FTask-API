package com.jimmyerc.ftask.shared.infrastructure.mail;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param from      sender address (with Gmail it must be the authenticated account)
 * @param fromName  sender display name
 * @param transport {@code smtp} (default: Mailpit in dev) or {@code gmail-api} (prod: Render's free
 *                  plan blocks outbound SMTP, the Gmail API goes over HTTPS)
 * @param gmail     OAuth 2.0 credentials, only for {@code gmail-api}
 */
@ConfigurationProperties("ftask.mail")
public record MailProperties(String from, String fromName, String transport, Gmail gmail) {

	/**
	 * @param refreshToken long-lived token authorized for the {@code gmail.send} scope
	 * @param tokenUri     Google's OAuth token endpoint
	 * @param apiUri       Gmail API base URI
	 */
	public record Gmail(String clientId, String clientSecret, String refreshToken, String tokenUri, String apiUri) {
	}

}
