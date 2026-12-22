package com.jimmyerc.ftask.metrics.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class FinishEstimateTest {

	private static final Instant NOW = Instant.parse("2026-12-21T18:00:00Z");
	private static final FinishEstimate.Timer DEFAULTS = new FinishEstimate.Timer(25, 5, 15, 4);

	@Test
	void nothingLeftFinishesNow() {
		FinishEstimate estimate = estimate(0, 0, DEFAULTS);

		assertThat(estimate.totalMinutes()).isZero();
		assertThat(estimate.shortBreaks()).isZero();
		assertThat(estimate.longBreaks()).isZero();
		assertThat(estimate.finishAt()).isEqualTo(NOW);
	}

	@Test
	void onePomodoroHasNoBreak() {
		FinishEstimate estimate = estimate(1, 1, DEFAULTS);

		assertThat(estimate.totalMinutes()).isEqualTo(25);
		assertThat(estimate.shortBreaks()).isZero();
		assertThat(estimate.finishAt()).isEqualTo(Instant.parse("2026-12-21T18:25:00Z"));
	}

	@Test
	void anExactMultipleOfTheIntervalSkipsTheLastLongBreak() {
		// 4 Pomodoros: 3 breaks, all short (the long one would come after the fourth).
		FinishEstimate four = estimate(1, 4, DEFAULTS);
		assertThat(four.shortBreaks()).isEqualTo(3);
		assertThat(four.longBreaks()).isZero();
		assertThat(four.totalMinutes()).isEqualTo(4 * 25 + 3 * 5);

		// 8 Pomodoros: 7 breaks, one long.
		FinishEstimate eight = estimate(2, 8, DEFAULTS);
		assertThat(eight.shortBreaks()).isEqualTo(6);
		assertThat(eight.longBreaks()).isEqualTo(1);
		assertThat(eight.totalMinutes()).isEqualTo(8 * 25 + 6 * 5 + 15);
	}

	@Test
	void fivePomodorosIncludeOneLongBreak() {
		FinishEstimate estimate = estimate(2, 5, DEFAULTS);

		assertThat(estimate.shortBreaks()).isEqualTo(3);
		assertThat(estimate.longBreaks()).isEqualTo(1);
		assertThat(estimate.totalMinutes()).isEqualTo(5 * 25 + 3 * 5 + 15);
	}

	@Test
	void anIntervalOfOneMakesEveryBreakLong() {
		FinishEstimate estimate = estimate(1, 3, new FinishEstimate.Timer(50, 10, 30, 1));

		assertThat(estimate.shortBreaks()).isZero();
		assertThat(estimate.longBreaks()).isEqualTo(2);
		assertThat(estimate.totalMinutes()).isEqualTo(3 * 50 + 2 * 30);
	}

	private static FinishEstimate estimate(int tasks, int pomodoros, FinishEstimate.Timer timer) {
		return FinishEstimate.calculate(new FinishEstimate.RemainingWork(tasks, pomodoros), timer, NOW);
	}

}
