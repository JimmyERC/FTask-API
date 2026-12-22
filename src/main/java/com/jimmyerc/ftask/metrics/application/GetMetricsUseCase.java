package com.jimmyerc.ftask.metrics.application;

import com.jimmyerc.ftask.metrics.domain.model.Metrics;
import com.jimmyerc.ftask.metrics.domain.model.Period;
import com.jimmyerc.ftask.metrics.domain.port.MetricsQueries;
import com.jimmyerc.ftask.user.domain.exception.UserNotFoundException;
import com.jimmyerc.ftask.user.domain.port.UserRepository;
import java.time.Clock;
import java.time.ZoneId;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetMetricsUseCase {

	private final MetricsQueries queries;
	private final UserRepository users;
	private final Clock clock;

	public GetMetricsUseCase(MetricsQueries queries, UserRepository users, Clock clock) {
		this.queries = queries;
		this.users = users;
		this.clock = clock;
	}

	/** The period is the one containing "now" in the user's timezone. */
	@Transactional(readOnly = true)
	public Result get(UUID userId, Period period) {
		ZoneId zone = users.findById(userId).orElseThrow(UserNotFoundException::new).getTimezone();
		Period.Range range = period.rangeAt(clock.instant(), zone);
		return new Result(period, zone, range, queries.forUser(userId, range));
	}

	public record Result(Period period, ZoneId timezone, Period.Range range, Metrics metrics) {
	}

}
