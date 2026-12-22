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
@Table(name = "pomodoro_settings")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
class PomodoroSettingsJpaEntity {

	@Id
	@Column(name = "user_id")
	private UUID userId;

	@Column(name = "focus_minutes", nullable = false)
	private int focusMinutes;

	@Column(name = "short_break_minutes", nullable = false)
	private int shortBreakMinutes;

	@Column(name = "long_break_minutes", nullable = false)
	private int longBreakMinutes;

	@Column(name = "long_break_interval", nullable = false)
	private int longBreakInterval;

	@Column(name = "auto_complete_tasks", nullable = false)
	private boolean autoCompleteTasks;

	@Column(name = "auto_start_breaks", nullable = false)
	private boolean autoStartBreaks;

	@Column(name = "auto_start_focus", nullable = false)
	private boolean autoStartFocus;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

}
