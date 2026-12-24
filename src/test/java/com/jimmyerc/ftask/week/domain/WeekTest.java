package com.jimmyerc.ftask.week.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.week.domain.model.Week;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class WeekTest {

	private static final ZoneId EL_SALVADOR = ZoneId.of("America/El_Salvador");

	@Test
	void sundayUntilMidnightIsStillTheSameWeek() {
		// 2026-12-27 is a Sunday; El Salvador is UTC-6.
		Week week = Week.at(Instant.parse("2026-12-28T05:59:59Z"), EL_SALVADOR);

		assertThat(week.monday()).isEqualTo(LocalDate.of(2026, 12, 21));
		assertThat(week.sunday()).isEqualTo(LocalDate.of(2026, 12, 27));
		assertThat(week.end()).isEqualTo(Instant.parse("2026-12-28T06:00:00Z"));
	}

	@Test
	void midnightStartsTheNextWeek() {
		Week week = Week.at(Instant.parse("2026-12-28T06:00:00Z"), EL_SALVADOR);

		assertThat(week.monday()).isEqualTo(LocalDate.of(2026, 12, 28));
		assertThat(week.previous().monday()).isEqualTo(LocalDate.of(2026, 12, 21));
	}

}
