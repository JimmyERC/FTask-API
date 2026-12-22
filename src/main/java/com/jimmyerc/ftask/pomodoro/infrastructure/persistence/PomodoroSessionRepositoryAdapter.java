package com.jimmyerc.ftask.pomodoro.infrastructure.persistence;

import com.jimmyerc.ftask.pomodoro.domain.model.PomodoroSession;
import com.jimmyerc.ftask.pomodoro.domain.port.PomodoroSessionRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class PomodoroSessionRepositoryAdapter implements PomodoroSessionRepository {

	private final SpringDataPomodoroSessionRepository jpa;

	PomodoroSessionRepositoryAdapter(SpringDataPomodoroSessionRepository jpa) {
		this.jpa = jpa;
	}

	@Override
	public PomodoroSession save(PomodoroSession session) {
		return toDomain(jpa.save(new PomodoroSessionJpaEntity(session.getId(), session.getUserId(),
				session.getTaskId(), session.getStartedAt(), session.getEndedAt(), session.getStatus(),
				session.getCreatedAt())));
	}

	@Override
	public List<PomodoroSession> findAllByTaskId(UUID taskId) {
		return jpa.findByTaskIdOrderByStartedAtDesc(taskId).stream()
				.map(PomodoroSessionRepositoryAdapter::toDomain)
				.toList();
	}

	private static PomodoroSession toDomain(PomodoroSessionJpaEntity entity) {
		return PomodoroSession.restore(entity.getId(), entity.getUserId(), entity.getTaskId(),
				entity.getStartedAt(), entity.getEndedAt(), entity.getStatus(), entity.getCreatedAt());
	}

}
