package com.jimmyerc.ftask.pomodoro.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "pomodoro_cycles")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
class PomodoroCycleJpaEntity {

	@Id
	@Column(name = "user_id")
	private UUID userId;

	@Column(nullable = false)
	private int completed;

	@Column(name = "last_completed_at")
	private Instant lastCompletedAt;

}
