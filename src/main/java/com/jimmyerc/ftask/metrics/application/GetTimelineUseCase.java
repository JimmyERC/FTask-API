package com.jimmyerc.ftask.metrics.application;

import com.jimmyerc.ftask.metrics.domain.model.Period;
import com.jimmyerc.ftask.metrics.domain.model.Timeline;
import com.jimmyerc.ftask.metrics.domain.port.MetricsQueries;
import com.jimmyerc.ftask.user.domain.exception.UserNotFoundException;
import com.jimmyerc.ftask.user.domain.port.UserRepository;
import java.time.Clock;
import java.time.ZoneId;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetTimelineUseCase {

	private final MetricsQueries queries;
	private final UserRepository users;
	private final Clock clock;

	public GetTimelineUseCase(MetricsQueries queries, UserRepository users, Clock clock) {
		this.queries = queries;
		this.users = users;
		this.clock = clock;
	}

	/** The same period as {@link GetMetricsUseCase}, so both always add up to the same. */
	@Transactional(readOnly = true)
	public Result get(UUID userId, Period period) {
		ZoneId zone = users.findById(userId).orElseThrow(UserNotFoundException::new).getTimezone();
		Period.Range range = period.rangeAt(clock.instant(), zone);
		Timeline.Granularity granularity = Timeline.Granularity.of(period);
		Timeline timeline = Timeline.fill(granularity, range.from().atZone(zone).toLocalDate(),
				range.to().atZone(zone).toLocalDate(), queries.focusByStep(userId, range, granularity, zone));
		return new Result(period, zone, timeline);
	}

	public record Result(Period period, ZoneId timezone, Timeline timeline) {
	}

}
