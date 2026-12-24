package com.jimmyerc.ftask.metrics.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TimelineTest {

	@Test
	void daysWithoutSessionsAreZero() {
		LocalDate monday = LocalDate.of(2026, 12, 21);
		Timeline.Focus focus = new Timeline.Focus(2, 3000);

		Timeline timeline = Timeline.fill(Timeline.Granularity.DAY, monday, monday.plusWeeks(1),
				Map.of(monday.plusDays(2), focus));

		assertThat(timeline.points()).hasSize(7);
		assertThat(timeline.points().get(0)).isEqualTo(new Timeline.Point(monday, new Timeline.Focus(0, 0)));
		assertThat(timeline.points().get(2).focus()).isEqualTo(focus);
	}

	@Test
	void aYearHasTwelveMonths() {
		Timeline timeline = Timeline.fill(Timeline.Granularity.of(Period.YEAR), LocalDate.of(2026, 1, 1),
				LocalDate.of(2027, 1, 1), Map.of());

		assertThat(timeline.granularity()).isEqualTo(Timeline.Granularity.MONTH);
		assertThat(timeline.points()).hasSize(12);
		assertThat(timeline.points().getLast().date()).isEqualTo(LocalDate.of(2026, 12, 1));
	}

	@Test
	void shorterPeriodsGoByDay() {
		assertThat(Timeline.Granularity.of(Period.TODAY)).isEqualTo(Timeline.Granularity.DAY);
		assertThat(Timeline.Granularity.of(Period.WEEK)).isEqualTo(Timeline.Granularity.DAY);
		assertThat(Timeline.Granularity.of(Period.MONTH)).isEqualTo(Timeline.Granularity.DAY);
	}

}
