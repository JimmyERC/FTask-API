package com.jimmyerc.ftask.pomodoro.infrastructure.persistence;

import com.jimmyerc.ftask.pomodoro.domain.model.PomodoroSettings;
import com.jimmyerc.ftask.pomodoro.domain.port.PomodoroSettingsRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class PomodoroSettingsRepositoryAdapter implements PomodoroSettingsRepository {

	private final SpringDataPomodoroSettingsRepository jpa;

	PomodoroSettingsRepositoryAdapter(SpringDataPomodoroSettingsRepository jpa) {
		this.jpa = jpa;
	}

	@Override
	public Optional<PomodoroSettings> findByUserId(UUID userId) {
		return jpa.findById(userId).map(PomodoroSettingsRepositoryAdapter::toDomain);
	}

	@Override
	public PomodoroSettings save(PomodoroSettings settings) {
		return toDomain(jpa.save(new PomodoroSettingsJpaEntity(settings.getUserId(), settings.getFocusMinutes(),
				settings.getShortBreakMinutes(), settings.getLongBreakMinutes(), settings.getLongBreakInterval(),
				settings.isAutoCompleteTasks(), settings.isAutoStartBreaks(), settings.isAutoStartFocus(),
				settings.getUpdatedAt())));
	}

	private static PomodoroSettings toDomain(PomodoroSettingsJpaEntity entity) {
		return PomodoroSettings.restore(entity.getUserId(), entity.getFocusMinutes(), entity.getShortBreakMinutes(),
				entity.getLongBreakMinutes(), entity.getLongBreakInterval(), entity.isAutoCompleteTasks(),
				entity.isAutoStartBreaks(), entity.isAutoStartFocus(), entity.getUpdatedAt());
	}

}
