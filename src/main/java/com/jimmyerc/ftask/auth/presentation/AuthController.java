package com.jimmyerc.ftask.auth.presentation;

import com.jimmyerc.ftask.auth.application.EmailVerificationUseCase;
import com.jimmyerc.ftask.auth.application.LoginUseCase;
import com.jimmyerc.ftask.auth.application.SessionUseCase;
import com.jimmyerc.ftask.auth.presentation.AuthRequests.CodeRequest;
import com.jimmyerc.ftask.auth.presentation.AuthRequests.EmailRequest;
import com.jimmyerc.ftask.auth.presentation.AuthRequests.LoginRequest;
import com.jimmyerc.ftask.auth.presentation.AuthRequests.RefreshTokenRequest;
import com.jimmyerc.ftask.shared.presentation.MessageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Registration lives in the user module ({@code POST /api/v1/auth/register}). */
@Tag(name = "Auth", description = "Email verification, login with password or OTP, and tokens. Public.")
@RestController
@RequestMapping("/api/v1/auth")
class AuthController {

	private static final MessageResponse CODE_SENT =
			new MessageResponse("If the email can receive a code, it has been sent");

	private final EmailVerificationUseCase emailVerification;
	private final LoginUseCase login;
	private final SessionUseCase session;

	AuthController(EmailVerificationUseCase emailVerification, LoginUseCase login, SessionUseCase session) {
		this.emailVerification = emailVerification;
		this.login = login;
		this.session = session;
	}

	@Operation(summary = "Verify the email with the code sent at registration")
	@PostMapping("/verify-email")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void verifyEmail(@Valid @RequestBody CodeRequest request) {
		emailVerification.verify(request.email(), request.code());
	}

	@Operation(summary = "Send a new verification code (at most one per minute)")
	@PostMapping("/verify-email/resend")
	@ResponseStatus(HttpStatus.ACCEPTED)
	MessageResponse resendVerification(@Valid @RequestBody EmailRequest request) {
		emailVerification.resend(request.email());
		return CODE_SENT;
	}

	@Operation(summary = "Log in with email and password")
	@PostMapping("/login")
	TokenResponse login(@Valid @RequestBody LoginRequest request) {
		return TokenResponse.from(login.withPassword(request.email(), request.password()));
	}

	@Operation(summary = "Send a login code by email")
	@PostMapping("/login/otp/request")
	@ResponseStatus(HttpStatus.ACCEPTED)
	MessageResponse requestLoginOtp(@Valid @RequestBody EmailRequest request) {
		login.requestOtp(request.email());
		return CODE_SENT;
	}

	@Operation(summary = "Log in with the emailed code")
	@PostMapping("/login/otp/verify")
	TokenResponse loginWithOtp(@Valid @RequestBody CodeRequest request) {
		return TokenResponse.from(login.withOtp(request.email(), request.code()));
	}

	@Operation(summary = "Exchange a refresh token for new tokens (it is rotated)")
	@PostMapping("/refresh")
	TokenResponse refresh(@Valid @RequestBody RefreshTokenRequest request) {
		return TokenResponse.from(session.refresh(request.refreshToken()));
	}

	@Operation(summary = "Revoke a refresh token")
	@PostMapping("/logout")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void logout(@Valid @RequestBody RefreshTokenRequest request) {
		session.logout(request.refreshToken());
	}

}
