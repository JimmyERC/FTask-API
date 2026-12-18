package com.jimmyerc.ftask.shared.infrastructure.security;

import com.jimmyerc.ftask.shared.domain.port.PasswordHasher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class BCryptPasswordHasher implements PasswordHasher {

	private final PasswordEncoder passwordEncoder;

	public BCryptPasswordHasher(PasswordEncoder passwordEncoder) {
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	public String hash(String raw) {
		return passwordEncoder.encode(raw);
	}

	@Override
	public boolean matches(String raw, String hash) {
		return passwordEncoder.matches(raw, hash);
	}

}
