package com.jimmyerc.ftask.pomodoro.domain.port;

import com.jimmyerc.ftask.pomodoro.domain.model.PomodoroSettings;
import java.util.Optional;
import java.util.UUID;

public interface PomodoroSettingsRepository {

	Optional<PomodoroSettings> findByUserId(UUID userId);

	PomodoroSettings save(PomodoroSettings settings);

}
