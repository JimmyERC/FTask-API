package com.jimmyerc.ftask.pomodoro.application;

import com.jimmyerc.ftask.pomodoro.domain.model.PomodoroSettings;
import com.jimmyerc.ftask.pomodoro.domain.port.PomodoroSettingsRepository;
import com.jimmyerc.ftask.user.domain.event.UserRegisteredEvent;
import java.time.Clock;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
class CreateDefaultSettingsOnRegistration {

	private final PomodoroSettingsRepository settings;
	private final Clock clock;

	CreateDefaultSettingsOnRegistration(PomodoroSettingsRepository settings, Clock clock) {
		this.settings = settings;
		this.clock = clock;
	}

	@EventListener
	void on(UserRegisteredEvent event) {
		settings.save(PomodoroSettings.defaultsFor(event.userId(), clock.instant()));
	}

}
