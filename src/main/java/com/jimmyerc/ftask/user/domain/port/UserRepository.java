package com.jimmyerc.ftask.user.domain.port;

import com.jimmyerc.ftask.user.domain.model.User;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository {

	Optional<User> findById(UUID id);

	/** @param email already normalized */
	Optional<User> findByEmail(String email);

	boolean existsByEmail(String email);

	User save(User user);

}
