package com.jimmyerc.ftask.metrics.domain.port;

import com.jimmyerc.ftask.metrics.domain.model.FinishEstimate;
import com.jimmyerc.ftask.metrics.domain.model.Metrics;
import com.jimmyerc.ftask.metrics.domain.model.Period;
import com.jimmyerc.ftask.metrics.domain.model.Timeline;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.UUID;

/** Read-only aggregates over sessions, tasks and projects. Deleted tasks and projects are left out. */
public interface MetricsQueries {

	Metrics forUser(UUID userId, Period.Range range);

	/** Focus work by the first day of each step in {@code zone}; steps without sessions are left out. */
	Map<LocalDate, Timeline.Focus> focusByStep(UUID userId, Period.Range range, Timeline.Granularity granularity,
			ZoneId zone);

	/** Unfinished tasks of the user, or of one of their projects when {@code projectId} is not null. */
	FinishEstimate.RemainingWork remainingWork(UUID userId, UUID projectId);

}
