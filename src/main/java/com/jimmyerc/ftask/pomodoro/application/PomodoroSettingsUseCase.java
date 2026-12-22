package com.jimmyerc.ftask.pomodoro.application;

import com.jimmyerc.ftask.pomodoro.domain.model.PomodoroSettings;
import com.jimmyerc.ftask.pomodoro.domain.port.PomodoroSettingsRepository;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PomodoroSettingsUseCase {

	private final PomodoroSettingsRepository settings;
	private final Clock clock;

	public PomodoroSettingsUseCase(PomodoroSettingsRepository settings, Clock clock) {
		this.settings = settings;
		this.clock = clock;
	}

	/** Registration creates the settings; the defaults cover any user left without them. */
	@Transactional
	public PomodoroSettings get(UUID userId) {
		return settings.findByUserId(userId)
				.orElseGet(() -> settings.save(PomodoroSettings.defaultsFor(userId, clock.instant())));
	}

	@Transactional
	public PomodoroSettings update(UUID userId, PomodoroSettings.Changes changes) {
		PomodoroSettings current = get(userId);
		current.update(changes, clock.instant());
		return settings.save(current);
	}

}
