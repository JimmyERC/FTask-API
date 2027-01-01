package com.jimmyerc.ftask.pomodoro.application;

import com.jimmyerc.ftask.pomodoro.domain.model.PomodoroCycle;
import com.jimmyerc.ftask.pomodoro.domain.model.PomodoroSettings;
import com.jimmyerc.ftask.pomodoro.domain.port.PomodoroCycleRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Decides which Pomodoro of the cycle comes now and which break follows it. */
@Service
public class PomodoroCycleUseCase {

	private final PomodoroCycleRepository cycles;
	private final PomodoroSettingsUseCase settings;
	private final Clock clock;

	public PomodoroCycleUseCase(PomodoroCycleRepository cycles, PomodoroSettingsUseCase settings, Clock clock) {
		this.cycles = cycles;
		this.settings = settings;
		this.clock = clock;
	}

	@Transactional
	public Result get(UUID userId) {
		return resultOf(cycles.findByUserId(userId).orElseGet(() -> PomodoroCycle.startFor(userId)));
	}

	@Transactional
	public Result complete(UUID userId, Instant startedAt, Instant endedAt) {
		PomodoroCycle cycle = cycles.getForUpdate(userId);
		cycle.complete(startedAt, endedAt, settings.get(userId), clock.instant());
		return resultOf(cycles.save(cycle));
	}

	@Transactional
	public Result reset(UUID userId) {
		PomodoroCycle cycle = cycles.getForUpdate(userId);
		cycle.reset();
		return resultOf(cycles.save(cycle));
	}

	private Result resultOf(PomodoroCycle cycle) {
		PomodoroSettings current = settings.get(cycle.getUserId());
		return new Result(cycle.positionAt(clock.instant(), current), PomodoroCycle.idleLimit(current));
	}

	/** The position of a Pomodoro that starts now. */
	public record Result(PomodoroCycle.Position position, Duration idleLimit) {
	}

}
