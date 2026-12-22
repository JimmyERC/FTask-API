package com.jimmyerc.ftask.metrics.domain.port;

import com.jimmyerc.ftask.metrics.domain.model.Metrics;
import com.jimmyerc.ftask.metrics.domain.model.Period;
import java.util.UUID;

/** Read-only aggregates over sessions, tasks and projects. Deleted tasks and projects are left out. */
public interface MetricsQueries {

	Metrics forUser(UUID userId, Period.Range range);

}
