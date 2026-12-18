package com.jimmyerc.ftask.auth.application;

import com.jimmyerc.ftask.auth.domain.model.OtpPurpose;
import com.jimmyerc.ftask.shared.domain.exception.ConflictException;
import com.jimmyerc.ftask.shared.domain.exception.InvalidRequestException;
import com.jimmyerc.ftask.shared.domain.exception.TooManyRequestsException;
import com.jimmyerc.ftask.user.domain.model.User;
import com.jimmyerc.ftask.user.domain.port.UserRepository;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmailVerificationUseCase {

	private static final String INVALID_CODE = "The code is invalid or has expired";

	private final UserRepository users;
	private final OtpService otpService;
	private final Clock clock;

	public EmailVerificationUseCase(UserRepository users, OtpService otpService, Clock clock) {
		this.users = users;
		this.otpService = otpService;
		this.clock = clock;
	}

	/** {@code noRollbackFor}: a wrong guess must still count as an attempt. */
	@Transactional(noRollbackFor = InvalidRequestException.class)
	public void verify(String email, String code) {
		User user = users.findByEmail(User.normalizeEmail(email))
				.orElseThrow(() -> new InvalidRequestException(INVALID_CODE));
		if (user.isEmailVerified()) {
			throw new ConflictException("The email is already verified");
		}
		if (!otpService.verify(user.getId(), OtpPurpose.EMAIL_VERIFICATION, code)) {
			throw new InvalidRequestException(INVALID_CODE);
		}
		user.verifyEmail(clock.instant());
		users.save(user);
	}

	/** Unknown emails are ignored silently, like the OTP login request. */
	@Transactional
	public void resend(String email) {
		User user = users.findByEmail(User.normalizeEmail(email)).orElse(null);
		if (user == null) {
			return;
		}
		if (user.isEmailVerified()) {
			throw new ConflictException("The email is already verified");
		}
		if (otpService.isInCooldown(user.getId(), OtpPurpose.EMAIL_VERIFICATION)) {
			throw new TooManyRequestsException("Wait a minute before requesting another code");
		}
		otpService.issueAndSend(user.getId(), user.getEmail(), user.getUsername(), OtpPurpose.EMAIL_VERIFICATION);
	}

}
