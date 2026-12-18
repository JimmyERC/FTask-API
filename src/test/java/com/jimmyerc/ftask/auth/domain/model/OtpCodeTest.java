package com.jimmyerc.ftask.auth.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OtpCodeTest {

	private static final Instant NOW = Instant.parse("2026-12-18T12:00:00Z");

	private final OtpCode code = OtpCode.issue(UUID.randomUUID(), OtpPurpose.LOGIN, "hash", NOW,
			Duration.ofMinutes(10));

	@Test
	void isUsableUntilItExpires() {
		assertThat(code.isUsable(NOW.plusSeconds(599), 5)).isTrue();
		assertThat(code.isUsable(NOW.plusSeconds(600), 5)).isFalse();
	}

	@Test
	void dieWhenUsedOrAfterTooManyAttempts() {
		for (int i = 0; i < 5; i++) {
			code.registerFailedAttempt();
		}
		assertThat(code.isUsable(NOW, 5)).isFalse();

		OtpCode other = OtpCode.issue(UUID.randomUUID(), OtpPurpose.LOGIN, "hash", NOW, Duration.ofMinutes(10));
		other.markUsed();
		assertThat(other.isUsable(NOW, 5)).isFalse();
	}

}
