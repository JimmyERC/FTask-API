package com.jimmyerc.ftask.pomodoro.presentation;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** Every field is optional; the ones left out do not change. Minutes go from 1 to 300 (5 h). */
public record PomodoroSettingsRequest(
		@Min(1) @Max(300) Integer focusMinutes,
		@Min(1) @Max(300) Integer shortBreakMinutes,
		@Min(1) @Max(300) Integer longBreakMinutes,
		@Min(1) @Max(10) Integer longBreakInterval,
		Boolean autoCompleteTasks,
		Boolean autoStartBreaks,
		Boolean autoStartFocus) {
}
