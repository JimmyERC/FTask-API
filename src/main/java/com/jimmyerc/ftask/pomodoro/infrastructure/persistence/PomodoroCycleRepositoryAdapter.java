package com.jimmyerc.ftask.pomodoro.infrastructure.persistence;

import com.jimmyerc.ftask.pomodoro.domain.model.PomodoroCycle;
import com.jimmyerc.ftask.pomodoro.domain.port.PomodoroCycleRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class PomodoroCycleRepositoryAdapter implements PomodoroCycleRepository {

	private final SpringDataPomodoroCycleRepository jpa;

	PomodoroCycleRepositoryAdapter(SpringDataPomodoroCycleRepository jpa) {
		this.jpa = jpa;
	}

	@Override
	public Optional<PomodoroCycle> findByUserId(UUID userId) {
		return jpa.findById(userId).map(PomodoroCycleRepositoryAdapter::toDomain);
	}

	@Override
	public PomodoroCycle getForUpdate(UUID userId) {
		jpa.createIfMissing(userId);
		return toDomain(jpa.getForUpdate(userId));
	}

	@Override
	public PomodoroCycle save(PomodoroCycle cycle) {
		return toDomain(jpa.save(new PomodoroCycleJpaEntity(cycle.getUserId(), cycle.getCompleted(),
				cycle.getLastCompletedAt())));
	}

	private static PomodoroCycle toDomain(PomodoroCycleJpaEntity entity) {
		return PomodoroCycle.restore(entity.getUserId(), entity.getCompleted(), entity.getLastCompletedAt());
	}

}
