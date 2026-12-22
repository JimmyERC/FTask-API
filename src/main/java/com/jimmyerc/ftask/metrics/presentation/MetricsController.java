package com.jimmyerc.ftask.metrics.presentation;

import com.jimmyerc.ftask.metrics.application.EstimateFinishUseCase;
import com.jimmyerc.ftask.metrics.application.GetMetricsUseCase;
import com.jimmyerc.ftask.metrics.domain.model.Period;
import com.jimmyerc.ftask.shared.presentation.CurrentUserId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Metrics", description = "Computed in the user timezone.")
@RestController
@RequestMapping("/api/v1/metrics")
class MetricsController {

	private final GetMetricsUseCase metrics;
	private final EstimateFinishUseCase estimation;

	MetricsController(GetMetricsUseCase metrics, EstimateFinishUseCase estimation) {
		this.metrics = metrics;
		this.estimation = estimation;
	}

	@Operation(summary = "Productivity metrics for today, this week, this month or this year")
	@GetMapping
	MetricsResponse get(@CurrentUserId UUID userId, @RequestParam(defaultValue = "TODAY") Period period) {
		return MetricsResponse.from(metrics.get(userId, period));
	}

	@Operation(summary = "Estimated finish time of unfinished tasks")
	@GetMapping("/estimation")
	FinishEstimateResponse estimation(@CurrentUserId UUID userId, @RequestParam(required = false) UUID projectId) {
		return FinishEstimateResponse.from(estimation.estimate(userId, projectId));
	}

}
