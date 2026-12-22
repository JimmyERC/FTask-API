package com.jimmyerc.ftask.metrics.presentation;

import com.jimmyerc.ftask.metrics.application.EstimateFinishUseCase;
import com.jimmyerc.ftask.metrics.domain.model.FinishEstimate;
import java.time.OffsetDateTime;

/** {@code finishAt} in the user's timezone. */
public record FinishEstimateResponse(int pendingTasks, int remainingPomodoros, int shortBreaks, int longBreaks,
		long totalMinutes, String timezone, OffsetDateTime finishAt) {

	static FinishEstimateResponse from(EstimateFinishUseCase.Result result) {
		FinishEstimate e = result.estimate();
		return new FinishEstimateResponse(e.pendingTasks(), e.remainingPomodoros(), e.shortBreaks(), e.longBreaks(),
				e.totalMinutes(), result.timezone().getId(),
				e.finishAt().atZone(result.timezone()).toOffsetDateTime());
	}

}
