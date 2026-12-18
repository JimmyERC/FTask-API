package com.jimmyerc.ftask.user.application;

import com.jimmyerc.ftask.user.domain.exception.UserNotFoundException;
import com.jimmyerc.ftask.user.domain.model.User;
import com.jimmyerc.ftask.user.domain.port.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Partial update: only the fields sent (not null) change. */
@Service
public class UpdateProfileUseCase {

	private final UserRepository users;
	private final UserProfileAssembler assembler;
	private final Clock clock;

	public UpdateProfileUseCase(UserRepository users, UserProfileAssembler assembler, Clock clock) {
		this.users = users;
		this.assembler = assembler;
		this.clock = clock;
	}

	@Transactional
	public UserProfile update(Command command) {
		User user = users.findById(command.userId()).orElseThrow(UserNotFoundException::new);
		Instant now = clock.instant();
		if (command.username() != null) {
			user.rename(command.username(), now);
		}
		if (command.timezone() != null) {
			user.changeTimezone(User.parseTimezone(command.timezone()), now);
		}
		return assembler.toProfile(users.save(user));
	}

	public record Command(UUID userId, String username, String timezone) {
	}

}
