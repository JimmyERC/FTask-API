package com.jimmyerc.ftask.metrics.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class PeriodTest {

	private static final ZoneId EL_SALVADOR = ZoneId.of("America/El_Salvador");
	/** Wednesday 2026-12-23 at 23:30 in El Salvador (UTC-6). */
	private static final Instant NOW = Instant.parse("2026-12-24T05:30:00Z");

	@Test
	void todayFollowsTheUsersTimezoneNotUtc() {
		Period.Range range = Period.TODAY.rangeAt(NOW, EL_SALVADOR);

		assertThat(range.from()).isEqualTo(Instant.parse("2026-12-23T06:00:00Z"));
		assertThat(range.to()).isEqualTo(Instant.parse("2026-12-24T06:00:00Z"));
	}

	@Test
	void weekGoesFromMondayToSunday() {
		Period.Range range = Period.WEEK.rangeAt(NOW, EL_SALVADOR);

		assertThat(range.from()).isEqualTo(Instant.parse("2026-12-21T06:00:00Z"));
		assertThat(range.to()).isEqualTo(Instant.parse("2026-12-28T06:00:00Z"));
	}

	@Test
	void onMondayTheWeekStartsThatDay() {
		Instant monday = Instant.parse("2026-12-21T07:00:00Z");

		assertThat(Period.WEEK.rangeAt(monday, EL_SALVADOR).from()).isEqualTo(Instant.parse("2026-12-21T06:00:00Z"));
	}

	@Test
	void monthAndYear() {
		assertThat(Period.MONTH.rangeAt(NOW, EL_SALVADOR))
				.isEqualTo(new Period.Range(Instant.parse("2026-12-01T06:00:00Z"), Instant.parse("2027-01-01T06:00:00Z")));
		assertThat(Period.YEAR.rangeAt(NOW, EL_SALVADOR))
				.isEqualTo(new Period.Range(Instant.parse("2026-01-01T06:00:00Z"), Instant.parse("2027-01-01T06:00:00Z")));
	}

	@Test
	void handlesDaylightSavingDays() {
		// Madrid moves to summer time on 2026-03-29: that day lasts 23 hours.
		Period.Range range = Period.TODAY.rangeAt(Instant.parse("2026-03-29T12:00:00Z"), ZoneId.of("Europe/Madrid"));

		assertThat(range.from()).isEqualTo(Instant.parse("2026-03-28T23:00:00Z"));
		assertThat(range.to()).isEqualTo(Instant.parse("2026-03-29T22:00:00Z"));
	}

}
