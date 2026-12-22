package com.jimmyerc.ftask.pomodoro.presentation;

import com.jimmyerc.ftask.pomodoro.domain.model.PomodoroSettings;
import java.time.Instant;

public record PomodoroSettingsResponse(
		int focusMinutes,
		int shortBreakMinutes,
		int longBreakMinutes,
		int longBreakInterval,
		boolean autoCompleteTasks,
		boolean autoStartBreaks,
		boolean autoStartFocus,
		Instant updatedAt) {

	static PomodoroSettingsResponse from(PomodoroSettings settings) {
		return new PomodoroSettingsResponse(settings.getFocusMinutes(), settings.getShortBreakMinutes(),
				settings.getLongBreakMinutes(), settings.getLongBreakInterval(), settings.isAutoCompleteTasks(),
				settings.isAutoStartBreaks(), settings.isAutoStartFocus(), settings.getUpdatedAt());
	}

}
