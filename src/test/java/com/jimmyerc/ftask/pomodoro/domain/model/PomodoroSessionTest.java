package com.jimmyerc.ftask.pomodoro.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.jimmyerc.ftask.shared.domain.exception.InvalidRequestException;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PomodoroSessionTest {

	private static final Instant NOW = Instant.parse("2026-12-21T18:00:00Z");

	@Test
	void keepsTheRealDuration() {
		PomodoroSession session = record(NOW.minusSeconds(600), NOW, SessionStatus.INTERRUPTED);

		assertThat(session.duration()).isEqualTo(Duration.ofMinutes(10));
		assertThat(session.isCompleted()).isFalse();
	}

	@Test
	void mustEndAfterItStarts() {
		assertThatThrownBy(() -> record(NOW, NOW, SessionStatus.COMPLETED))
				.isInstanceOf(InvalidRequestException.class);
	}

	@Test
	void cannotEndInTheFuture() {
		assertThatThrownBy(() -> record(NOW, NOW.plus(Duration.ofMinutes(30)), SessionStatus.COMPLETED))
				.isInstanceOf(InvalidRequestException.class);
		assertThat(record(NOW.minusSeconds(1500), NOW.plusSeconds(60), SessionStatus.COMPLETED)).isNotNull();
	}

	@Test
	void cannotLastMoreThanADay() {
		assertThatThrownBy(() -> record(NOW.minus(Duration.ofHours(25)), NOW, SessionStatus.COMPLETED))
				.isInstanceOf(InvalidRequestException.class);
	}

	private static PomodoroSession record(Instant startedAt, Instant endedAt, SessionStatus status) {
		return PomodoroSession.record(UUID.randomUUID(), UUID.randomUUID(), startedAt, endedAt, status, NOW);
	}

}
