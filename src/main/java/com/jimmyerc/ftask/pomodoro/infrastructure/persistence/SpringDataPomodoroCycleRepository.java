package com.jimmyerc.ftask.pomodoro.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface SpringDataPomodoroCycleRepository extends JpaRepository<PomodoroCycleJpaEntity, UUID> {

	/** Two first Pomodoros at once must share the row, so the second insert does nothing. */
	@Modifying
	@NativeQuery("INSERT INTO pomodoro_cycles (user_id) VALUES (:userId) ON CONFLICT DO NOTHING")
	void createIfMissing(@Param("userId") UUID userId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from PomodoroCycleJpaEntity c where c.userId = :userId")
	PomodoroCycleJpaEntity getForUpdate(@Param("userId") UUID userId);

}
