package com.jimmyerc.ftask.pomodoro.infrastructure.persistence;

import com.jimmyerc.ftask.pomodoro.domain.model.SessionStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataPomodoroSessionRepository extends JpaRepository<PomodoroSessionJpaEntity, UUID> {

	List<PomodoroSessionJpaEntity> findByTaskIdOrderByStartedAtDesc(UUID taskId);

	/** The first one: there may be repeated sessions from before they were detected. */
	Optional<PomodoroSessionJpaEntity> findFirstByTaskIdAndStartedAtAndEndedAtAndStatusOrderByCreatedAt(UUID taskId,
			Instant startedAt, Instant endedAt, SessionStatus status);

}
