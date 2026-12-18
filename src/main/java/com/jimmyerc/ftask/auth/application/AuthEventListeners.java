package com.jimmyerc.ftask.auth.application;

import com.jimmyerc.ftask.auth.domain.model.OtpPurpose;
import com.jimmyerc.ftask.auth.domain.port.RefreshTokenRepository;
import com.jimmyerc.ftask.user.domain.event.PasswordChangedEvent;
import com.jimmyerc.ftask.user.domain.event.UserRegisteredEvent;
import java.time.Clock;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Runs inside the publisher's transaction: if the email fails, the registration rolls back. */
@Component
class AuthEventListeners {

	private final OtpService otpService;
	private final RefreshTokenRepository refreshTokens;
	private final Clock clock;

	AuthEventListeners(OtpService otpService, RefreshTokenRepository refreshTokens, Clock clock) {
		this.otpService = otpService;
		this.refreshTokens = refreshTokens;
		this.clock = clock;
	}

	@EventListener
	void sendVerificationCode(UserRegisteredEvent event) {
		otpService.issueAndSend(event.userId(), event.email(), event.username(), OtpPurpose.EMAIL_VERIFICATION);
	}

	@EventListener
	void closeSessions(PasswordChangedEvent event) {
		refreshTokens.revokeAllForUser(event.userId(), clock.instant());
	}

}
