package com.jimmyerc.ftask.pomodoro.presentation;

import com.jimmyerc.ftask.pomodoro.application.PomodoroSettingsUseCase;
import com.jimmyerc.ftask.pomodoro.domain.model.PomodoroSettings;
import com.jimmyerc.ftask.shared.presentation.CurrentUserId;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/pomodoro/settings")
class PomodoroSettingsController {

	private final PomodoroSettingsUseCase settings;

	PomodoroSettingsController(PomodoroSettingsUseCase settings) {
		this.settings = settings;
	}

	@GetMapping
	PomodoroSettingsResponse get(@CurrentUserId UUID userId) {
		return PomodoroSettingsResponse.from(settings.get(userId));
	}

	@PatchMapping
	PomodoroSettingsResponse update(@CurrentUserId UUID userId, @Valid @RequestBody PomodoroSettingsRequest request) {
		return PomodoroSettingsResponse.from(settings.update(userId, new PomodoroSettings.Changes(
				request.focusMinutes(), request.shortBreakMinutes(), request.longBreakMinutes(),
				request.longBreakInterval(), request.autoCompleteTasks(), request.autoStartBreaks(),
				request.autoStartFocus())));
	}

}
