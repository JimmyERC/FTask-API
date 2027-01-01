package com.jimmyerc.ftask.task.infrastructure.persistence;

import com.jimmyerc.ftask.task.domain.model.TaskStatus;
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
@Table(name = "tasks")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
class TaskJpaEntity {

	@Id
	private UUID id;

	@Column(name = "project_id", updatable = false)
	private UUID projectId;

	@Column(name = "user_id", nullable = false, updatable = false)
	private UUID userId;

	@Column(nullable = false)
	private String name;

	private String description;

	@Column(name = "estimated_pomodoros", nullable = false)
	private int estimatedPomodoros;

	@Column(name = "completed_pomodoros", nullable = false)
	private int completedPomodoros;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private TaskStatus status;

	@Column(nullable = false)
	private int position;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Column(name = "completed_at")
	private Instant completedAt;

	@Enumerated(EnumType.STRING)
	@Column(name = "status_before_project_completion")
	private TaskStatus statusBeforeProjectCompletion;

	@Column(name = "cleared_at")
	private Instant clearedAt;

	@Column(name = "deleted_at")
	private Instant deletedAt;

}
