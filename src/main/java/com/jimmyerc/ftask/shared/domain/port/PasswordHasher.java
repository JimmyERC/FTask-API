package com.jimmyerc.ftask.shared.domain.port;

/** One-way hashing for passwords and one-time codes. */
public interface PasswordHasher {

	String hash(String raw);

	boolean matches(String raw, String hash);

}
