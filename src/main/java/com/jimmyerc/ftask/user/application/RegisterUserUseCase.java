package com.jimmyerc.ftask.user.application;

import com.jimmyerc.ftask.shared.domain.exception.ConflictException;
import com.jimmyerc.ftask.shared.domain.port.PasswordHasher;
import com.jimmyerc.ftask.user.domain.event.UserRegisteredEvent;
import com.jimmyerc.ftask.user.domain.model.User;
import com.jimmyerc.ftask.user.domain.port.UserRepository;
import java.time.Clock;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates the account. Listeners of {@link UserRegisteredEvent} create the default
 * Pomodoro settings and send the verification code in the same transaction.
 */
@Service
public class RegisterUserUseCase {

	private final UserRepository users;
	private final PasswordHasher passwordHasher;
	private final ApplicationEventPublisher events;
	private final UserProfileAssembler assembler;
	private final Clock clock;

	public RegisterUserUseCase(UserRepository users, PasswordHasher passwordHasher,
			ApplicationEventPublisher events, UserProfileAssembler assembler, Clock clock) {
		this.users = users;
		this.passwordHasher = passwordHasher;
		this.events = events;
		this.assembler = assembler;
		this.clock = clock;
	}

	@Transactional
	public UserProfile register(Command command) {
		String email = User.normalizeEmail(command.email());
		if (users.existsByEmail(email)) {
			throw new ConflictException("The email is already registered");
		}
		User user = User.register(email, command.username(), passwordHasher.hash(command.password()),
				User.parseTimezone(command.timezone()), clock.instant());
		users.save(user);
		events.publishEvent(new UserRegisteredEvent(user.getId(), user.getEmail(), user.getUsername()));
		return assembler.toProfile(user);
	}

	public record Command(String email, String username, String password, String timezone) {
	}

}
