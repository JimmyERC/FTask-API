package com.jimmyerc.ftask.metrics.presentation;

import com.jimmyerc.ftask.metrics.application.GetMetricsUseCase;
import com.jimmyerc.ftask.metrics.domain.model.Metrics;
import com.jimmyerc.ftask.metrics.domain.model.Period;
import java.time.OffsetDateTime;

/** {@code from}/{@code to} in the user's timezone; {@code to} is exclusive. */
public record MetricsResponse(Period period, String timezone, OffsetDateTime from, OffsetDateTime to,
		long completedPomodoros, long focusMinutes, long focusSeconds, long completedTasks, long completedProjects,
		long inProgressProjects) {

	static MetricsResponse from(GetMetricsUseCase.Result result) {
		Metrics m = result.metrics();
		return new MetricsResponse(result.period(), result.timezone().getId(),
				result.range().from().atZone(result.timezone()).toOffsetDateTime(),
				result.range().to().atZone(result.timezone()).toOffsetDateTime(),
				m.completedPomodoros(), m.focusSeconds() / 60, m.focusSeconds(), m.completedTasks(),
				m.completedProjects(), m.inProgressProjects());
	}

}
