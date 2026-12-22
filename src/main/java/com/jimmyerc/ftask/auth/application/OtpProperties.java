package com.jimmyerc.ftask.auth.application;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param length         digits of the code
 * @param ttl            how long a code stays valid
 * @param maxAttempts    wrong guesses allowed before the code dies
 * @param resendCooldown minimum time between two codes for the same purpose (protects the Gmail quota)
 */
@ConfigurationProperties("ftask.auth.otp")
public record OtpProperties(int length, Duration ttl, int maxAttempts, Duration resendCooldown) {
}
