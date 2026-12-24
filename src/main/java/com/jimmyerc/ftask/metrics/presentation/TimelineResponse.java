package com.jimmyerc.ftask.metrics.presentation;

import com.jimmyerc.ftask.metrics.application.GetTimelineUseCase;
import com.jimmyerc.ftask.metrics.domain.model.Period;
import com.jimmyerc.ftask.metrics.domain.model.Timeline;
import java.time.LocalDate;
import java.util.List;

/** One point per day, or per month for a year, in the user's timezone. */
public record TimelineResponse(Period period, String timezone, Timeline.Granularity granularity,
		List<PointResponse> points) {

	static TimelineResponse from(GetTimelineUseCase.Result result) {
		return new TimelineResponse(result.period(), result.timezone().getId(), result.timeline().granularity(),
				result.timeline().points().stream().map(PointResponse::from).toList());
	}

	/** @param date first day of the step */
	public record PointResponse(LocalDate date, long completedPomodoros, long focusMinutes, long focusSeconds) {

		static PointResponse from(Timeline.Point point) {
			Timeline.Focus focus = point.focus();
			return new PointResponse(point.date(), focus.completedPomodoros(), focus.focusSeconds() / 60,
					focus.focusSeconds());
		}

	}

}
