package com.jimmyerc.ftask.pomodoro.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.jimmyerc.ftask.shared.domain.exception.InvalidRequestException;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PomodoroCycleTest {

	private static final UUID USER = UUID.randomUUID();
	private static final Instant TEN = Instant.parse("2027-01-04T10:00:00Z");
	/** 25 / 5 / 15 minutes, long break every 4: the limit is 30 minutes. */
	private static final PomodoroSettings DEFAULTS = PomodoroSettings.defaultsFor(USER, TEN);

	@Test
	void theFirstPomodoroOfAUserIsTheFirstOfTheCycle() {
		assertThat(PomodoroCycle.startFor(USER).positionAt(TEN, DEFAULTS))
				.isEqualTo(new PomodoroCycle.Position(1, 4, BreakType.SHORT));
	}

	@Test
	void theLastOneLeadsToTheLongBreak() {
		assertThat(cycle(3, TEN).positionAt(TEN, DEFAULTS))
				.isEqualTo(new PomodoroCycle.Position(4, 4, BreakType.LONG));
	}

	@Test
	void exactlyAtTheLimitTheCycleGoesOn() {
		assertThat(roundAfter(cycle(3, TEN), Duration.ofMinutes(30), DEFAULTS)).isEqualTo(4);
	}

	@Test
	void justOverTheLimitTheCycleStartsAgain() {
		PomodoroCycle cycle = cycle(3, TEN);
		Instant start = TEN.plus(Duration.ofMinutes(30)).plusMillis(1);
		assertThat(cycle.positionAt(start, DEFAULTS).round()).isEqualTo(1);

		complete(cycle, start, DEFAULTS);

		assertThat(cycle.getCompleted()).isEqualTo(1);
	}

	@Test
	void midnightDoesNotStartTheCycleAgain() {
		Instant beforeMidnight = Instant.parse("2027-01-04T23:55:00Z");
		assertThat(roundAfter(cycle(2, beforeMidnight), Duration.ofMinutes(10), DEFAULTS)).isEqualTo(3);
		// 23:55 in El Salvador.
		Instant beforeLocalMidnight = Instant.parse("2027-01-05T05:55:00Z");
		assertThat(roundAfter(cycle(2, beforeLocalMidnight), Duration.ofMinutes(10), DEFAULTS)).isEqualTo(3);
	}

	@Test
	void theLimitAndTheIntervalFollowTheSettingsOfTheUser() {
		PomodoroSettings custom = settings(20, 3);

		assertThat(PomodoroCycle.idleLimit(custom)).isEqualTo(Duration.ofMinutes(40));
		assertThat(roundAfter(cycle(2, TEN), Duration.ofMinutes(40), custom)).isEqualTo(3);
		assertThat(roundAfter(cycle(2, TEN), Duration.ofMinutes(41), custom)).isEqualTo(1);
		assertThat(cycle(2, TEN).positionAt(TEN, custom).nextBreak()).isEqualTo(BreakType.LONG);
	}

	@Test
	void aLowerIntervalInTheMiddleOfACycleLeadsToTheLongBreak() {
		PomodoroCycle cycle = cycle(3, TEN);

		assertThat(cycle.positionAt(TEN, settings(15, 2)))
				.isEqualTo(new PomodoroCycle.Position(2, 2, BreakType.LONG));
		complete(cycle, TEN, settings(15, 2));
		assertThat(cycle.getCompleted()).isZero();
	}

	@Test
	void theCycleStartsAgainAtTheLongBreakTakenOrSkipped() {
		PomodoroCycle cycle = cycle(3, TEN);
		complete(cycle, TEN, DEFAULTS);
		Instant end = cycle.getLastCompletedAt();

		assertThat(cycle.positionAt(end, DEFAULTS).round()).as("skipped").isEqualTo(1);
		assertThat(cycle.positionAt(end.plus(Duration.ofMinutes(15)), DEFAULTS).round()).as("taken").isEqualTo(1);
	}

	@Test
	void theTimeOfThePomodoroAndItsPausesAreNotInactivity() {
		PomodoroCycle cycle = cycle(1, TEN);

		cycle.complete(TEN.plusSeconds(300), TEN.plus(Duration.ofHours(2)), DEFAULTS, TEN.plus(Duration.ofHours(2)));

		assertThat(cycle.getCompleted()).isEqualTo(2);
	}

	@Test
	void afterAPomodoroDiscardedByALongPauseTheNextStartsACycle() {
		PomodoroCycle cycle = cycle(2, TEN);
		Instant discardedStart = TEN.plus(Duration.ofMinutes(5));
		Instant afterThePause = discardedStart.plus(PomodoroCycle.idleLimit(DEFAULTS)).plusMillis(1);

		assertThat(cycle.positionAt(afterThePause, DEFAULTS).round()).isEqualTo(1);
	}

	@Test
	void aRepeatedPomodoroCountsOnce() {
		PomodoroCycle cycle = PomodoroCycle.startFor(USER);

		complete(cycle, TEN, DEFAULTS);
		complete(cycle, TEN, DEFAULTS);

		assertThat(cycle.getCompleted()).isEqualTo(1);
	}

	@Test
	void resetStartsACycle() {
		PomodoroCycle cycle = cycle(3, TEN);

		cycle.reset();

		assertThat(cycle.positionAt(TEN, DEFAULTS).round()).isEqualTo(1);
	}

	@Test
	void rejectsImpossibleTimes() {
		PomodoroCycle cycle = PomodoroCycle.startFor(USER);

		assertThatThrownBy(() -> cycle.complete(TEN, TEN, DEFAULTS, TEN))
				.isInstanceOf(InvalidRequestException.class);
		assertThatThrownBy(() -> cycle.complete(TEN, TEN.plusSeconds(1500), DEFAULTS, TEN))
				.isInstanceOf(InvalidRequestException.class);
	}

	private static PomodoroCycle cycle(int completed, Instant lastCompletedAt) {
		return PomodoroCycle.restore(USER, completed, lastCompletedAt);
	}

	private static int roundAfter(PomodoroCycle cycle, Duration idle, PomodoroSettings settings) {
		return cycle.positionAt(cycle.getLastCompletedAt().plus(idle), settings).round();
	}

	private static void complete(PomodoroCycle cycle, Instant startedAt, PomodoroSettings settings) {
		Instant endedAt = startedAt.plus(Duration.ofMinutes(25));
		cycle.complete(startedAt, endedAt, settings, endedAt);
	}

	private static PomodoroSettings settings(int longBreakMinutes, int interval) {
		return PomodoroSettings.restore(USER, 25, 5, longBreakMinutes, interval, false, false, false, TEN);
	}

}
