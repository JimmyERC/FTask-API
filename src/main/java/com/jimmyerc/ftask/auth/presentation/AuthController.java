package com.jimmyerc.ftask.auth.presentation;

import com.jimmyerc.ftask.auth.application.EmailVerificationUseCase;
import com.jimmyerc.ftask.auth.application.LoginUseCase;
import com.jimmyerc.ftask.auth.application.SessionUseCase;
import com.jimmyerc.ftask.auth.presentation.AuthRequests.CodeRequest;
import com.jimmyerc.ftask.auth.presentation.AuthRequests.EmailRequest;
import com.jimmyerc.ftask.auth.presentation.AuthRequests.LoginRequest;
import com.jimmyerc.ftask.auth.presentation.AuthRequests.RefreshTokenRequest;
import com.jimmyerc.ftask.shared.presentation.MessageResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Registration lives in the user module ({@code POST /api/v1/auth/register}). */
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

	@PostMapping("/verify-email")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void verifyEmail(@Valid @RequestBody CodeRequest request) {
		emailVerification.verify(request.email(), request.code());
	}

	@PostMapping("/verify-email/resend")
	@ResponseStatus(HttpStatus.ACCEPTED)
	MessageResponse resendVerification(@Valid @RequestBody EmailRequest request) {
		emailVerification.resend(request.email());
		return CODE_SENT;
	}

	@PostMapping("/login")
	TokenResponse login(@Valid @RequestBody LoginRequest request) {
		return TokenResponse.from(login.withPassword(request.email(), request.password()));
	}

	@PostMapping("/login/otp/request")
	@ResponseStatus(HttpStatus.ACCEPTED)
	MessageResponse requestLoginOtp(@Valid @RequestBody EmailRequest request) {
		login.requestOtp(request.email());
		return CODE_SENT;
	}

	@PostMapping("/login/otp/verify")
	TokenResponse loginWithOtp(@Valid @RequestBody CodeRequest request) {
		return TokenResponse.from(login.withOtp(request.email(), request.code()));
	}

	@PostMapping("/refresh")
	TokenResponse refresh(@Valid @RequestBody RefreshTokenRequest request) {
		return TokenResponse.from(session.refresh(request.refreshToken()));
	}

	@PostMapping("/logout")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void logout(@Valid @RequestBody RefreshTokenRequest request) {
		session.logout(request.refreshToken());
	}

}
