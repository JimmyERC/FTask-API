package com.jimmyerc.ftask.metrics.presentation;

import com.jimmyerc.ftask.metrics.application.EstimateFinishUseCase;
import com.jimmyerc.ftask.metrics.application.GetMetricsUseCase;
import com.jimmyerc.ftask.metrics.domain.model.Period;
import com.jimmyerc.ftask.shared.presentation.CurrentUserId;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/metrics")
class MetricsController {

	private final GetMetricsUseCase metrics;
	private final EstimateFinishUseCase estimation;

	MetricsController(GetMetricsUseCase metrics, EstimateFinishUseCase estimation) {
		this.metrics = metrics;
		this.estimation = estimation;
	}

	@GetMapping
	MetricsResponse get(@CurrentUserId UUID userId, @RequestParam(defaultValue = "TODAY") Period period) {
		return MetricsResponse.from(metrics.get(userId, period));
	}

	@GetMapping("/estimation")
	FinishEstimateResponse estimation(@CurrentUserId UUID userId, @RequestParam(required = false) UUID projectId) {
		return FinishEstimateResponse.from(estimation.estimate(userId, projectId));
	}

}
