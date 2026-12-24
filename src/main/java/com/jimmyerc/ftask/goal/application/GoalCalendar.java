package com.jimmyerc.ftask.goal.application;

import com.jimmyerc.ftask.goal.domain.port.GoalRepository;
import com.jimmyerc.ftask.project.domain.event.ProjectCompletedEvent;
import com.jimmyerc.ftask.project.domain.event.ProjectReopenedEvent;
import com.jimmyerc.ftask.task.domain.event.TaskCompletionChangedEvent;
import com.jimmyerc.ftask.user.domain.exception.UserNotFoundException;
import com.jimmyerc.ftask.user.domain.port.UserRepository;
import java.time.Clock;
import java.util.UUID;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * The year of the user, and the converted items kept up to date with it. They are updated as soon as
 * their project or task changes, so a year closes with what was really done by 31 December.
 */
@Component
class GoalCalendar {

	private final GoalRepository goals;
	private final UserRepository users;
	private final Clock clock;

	GoalCalendar(GoalRepository goals, UserRepository users, Clock clock) {
		this.goals = goals;
		this.users = users;
		this.clock = clock;
	}

	/** In the timezone of the user. */
	int currentYear(UUID userId) {
		return clock.instant()
				.atZone(users.findById(userId).orElseThrow(UserNotFoundException::new).getTimezone())
				.getYear();
	}

	void syncLinkedItems(UUID userId) {
		goals.syncLinkedItems(userId, currentYear(userId));
	}

	@EventListener
	void on(ProjectCompletedEvent event) {
		syncLinkedItems(event.userId());
	}

	@EventListener
	void on(ProjectReopenedEvent event) {
		syncLinkedItems(event.userId());
	}

	@EventListener
	void on(TaskCompletionChangedEvent event) {
		syncLinkedItems(event.userId());
	}

}
