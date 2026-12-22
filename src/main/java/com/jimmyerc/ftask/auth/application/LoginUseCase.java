package com.jimmyerc.ftask.auth.application;

import com.jimmyerc.ftask.auth.domain.model.OtpPurpose;
import com.jimmyerc.ftask.shared.domain.exception.ForbiddenException;
import com.jimmyerc.ftask.shared.domain.exception.UnauthorizedException;
import com.jimmyerc.ftask.shared.domain.port.PasswordHasher;
import com.jimmyerc.ftask.user.domain.model.User;
import com.jimmyerc.ftask.user.domain.port.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoginUseCase {

	private static final String INVALID_CREDENTIALS = "Invalid email or password";
	private static final String INVALID_CODE = "The code is invalid or has expired";


	private final UserRepository users;
	private final PasswordHasher passwordHasher;
	private final OtpService otpService;
	private final AuthTokenService tokens;

	/** Compared when the email does not exist, so both cases take the same time. */
	private final String dummyHash;

	public LoginUseCase(UserRepository users, PasswordHasher passwordHasher, OtpService otpService,
			AuthTokenService tokens) {
		this.users = users;
		this.passwordHasher = passwordHasher;
		this.otpService = otpService;
		this.tokens = tokens;
		this.dummyHash = passwordHasher.hash("not-a-real-password");
	}

	@Transactional
	public AuthTokens withPassword(String email, String password) {
		User user = users.findByEmail(User.normalizeEmail(email)).orElse(null);
		String hash = user == null ? dummyHash : user.getPasswordHash();
		if (!passwordHasher.matches(password, hash) || user == null) {
			throw new UnauthorizedException(INVALID_CREDENTIALS);
		}
		requireVerified(user);
		return tokens.issueFor(user);
	}

	/**
	 * Always ends quietly, so the response never tells whether the email exists.
	 * Requests inside the cooldown are ignored to protect the mail quota.
	 */
	@Transactional
	public void requestOtp(String email) {
		users.findByEmail(User.normalizeEmail(email))
				.filter(User::isEmailVerified)
				.filter(user -> !otpService.isInCooldown(user.getId(), OtpPurpose.LOGIN))
				.ifPresent(user -> otpService.issueAndSend(user.getId(), user.getEmail(), user.getUsername(),
						OtpPurpose.LOGIN));
	}

	/** {@code noRollbackFor}: a wrong guess must still count as an attempt. */
	@Transactional(noRollbackFor = UnauthorizedException.class)
	public AuthTokens withOtp(String email, String code) {
		User user = users.findByEmail(User.normalizeEmail(email))
				.filter(User::isEmailVerified)
				.orElseThrow(() -> new UnauthorizedException(INVALID_CODE));
		if (!otpService.verify(user.getId(), OtpPurpose.LOGIN, code)) {
			throw new UnauthorizedException(INVALID_CODE);
		}
		return tokens.issueFor(user);
	}

	private static void requireVerified(User user) {
		if (!user.isEmailVerified()) {
			throw new ForbiddenException("Verify your email before logging in");
		}
	}

}
