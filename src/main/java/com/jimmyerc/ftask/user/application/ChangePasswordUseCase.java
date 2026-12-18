package com.jimmyerc.ftask.user.application;

import com.jimmyerc.ftask.shared.domain.exception.InvalidRequestException;
import com.jimmyerc.ftask.shared.domain.port.PasswordHasher;
import com.jimmyerc.ftask.user.domain.event.PasswordChangedEvent;
import com.jimmyerc.ftask.user.domain.exception.UserNotFoundException;
import com.jimmyerc.ftask.user.domain.model.User;
import com.jimmyerc.ftask.user.domain.port.UserRepository;
import java.time.Clock;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Listeners of {@link PasswordChangedEvent} close every open session (refresh tokens). */
@Service
public class ChangePasswordUseCase {

	private final UserRepository users;
	private final PasswordHasher passwordHasher;
	private final ApplicationEventPublisher events;
	private final Clock clock;

	public ChangePasswordUseCase(UserRepository users, PasswordHasher passwordHasher,
			ApplicationEventPublisher events, Clock clock) {
		this.users = users;
		this.passwordHasher = passwordHasher;
		this.events = events;
		this.clock = clock;
	}

	@Transactional
	public void change(Command command) {
		User user = users.findById(command.userId()).orElseThrow(UserNotFoundException::new);
		if (!passwordHasher.matches(command.currentPassword(), user.getPasswordHash())) {
			throw new InvalidRequestException("The current password is not correct");
		}
		if (command.currentPassword().equals(command.newPassword())) {
			throw new InvalidRequestException("The new password must be different from the current one");
		}
		user.changePasswordHash(passwordHasher.hash(command.newPassword()), clock.instant());
		users.save(user);
		events.publishEvent(new PasswordChangedEvent(user.getId()));
	}

	public record Command(UUID userId, String currentPassword, String newPassword) {
	}

}
