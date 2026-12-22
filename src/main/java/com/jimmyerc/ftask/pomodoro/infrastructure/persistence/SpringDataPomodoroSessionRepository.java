package com.jimmyerc.ftask.pomodoro.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataPomodoroSessionRepository extends JpaRepository<PomodoroSessionJpaEntity, UUID> {

	List<PomodoroSessionJpaEntity> findByTaskIdOrderByStartedAtDesc(UUID taskId);

}
