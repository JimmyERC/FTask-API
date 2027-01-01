package com.jimmyerc.ftask.pomodoro.presentation;

import com.jimmyerc.ftask.pomodoro.application.PomodoroCycleUseCase;
import com.jimmyerc.ftask.pomodoro.domain.model.BreakType;

public record PomodoroCycleResponse(int round, int interval, BreakType nextBreak, long idleLimitMinutes) {

	static PomodoroCycleResponse from(PomodoroCycleUseCase.Result result) {
		return new PomodoroCycleResponse(result.position().round(), result.position().interval(),
				result.position().nextBreak(), result.idleLimit().toMinutes());
	}

}
