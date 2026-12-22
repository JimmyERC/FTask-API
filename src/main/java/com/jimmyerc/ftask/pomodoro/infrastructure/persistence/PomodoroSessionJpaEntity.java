package com.jimmyerc.ftask.pomodoro.infrastructure.persistence;

import com.jimmyerc.ftask.pomodoro.domain.model.SessionStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "pomodoro_sessions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
class PomodoroSessionJpaEntity {

	@Id
	private UUID id;

	@Column(name = "user_id", nullable = false, updatable = false)
	private UUID userId;

	@Column(name = "task_id", nullable = false, updatable = false)
	private UUID taskId;

	@Column(name = "started_at", nullable = false, updatable = false)
	private Instant startedAt;

	@Column(name = "ended_at", nullable = false, updatable = false)
	private Instant endedAt;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, updatable = false)
	private SessionStatus status;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

}
