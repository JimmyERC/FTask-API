package com.jimmyerc.ftask.pomodoro.infrastructure.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataPomodoroSettingsRepository extends JpaRepository<PomodoroSettingsJpaEntity, UUID> {
}
