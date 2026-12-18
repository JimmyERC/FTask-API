package com.jimmyerc.ftask.shared.infrastructure.mail;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param from     sender address (with Gmail it must be the authenticated account)
 * @param fromName sender display name
 */
@ConfigurationProperties("ftask.mail")
public record MailProperties(String from, String fromName) {
}
