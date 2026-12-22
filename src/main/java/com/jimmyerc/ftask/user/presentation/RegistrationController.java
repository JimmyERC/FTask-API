package com.jimmyerc.ftask.user.presentation;

import com.jimmyerc.ftask.user.application.RegisterUserUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Auth")
@RestController
@RequestMapping("/api/v1/auth")
class RegistrationController {

	private final RegisterUserUseCase registerUser;

	RegistrationController(RegisterUserUseCase registerUser) {
		this.registerUser = registerUser;
	}

	@Operation(summary = "Register; a verification code is emailed")
	@PostMapping("/register")
	ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
		var profile = registerUser.register(new RegisterUserUseCase.Command(request.email(), request.username(),
				request.password(), request.timezone()));
		return ResponseEntity.created(URI.create("/api/v1/users/me")).body(UserResponse.from(profile));
	}

}
