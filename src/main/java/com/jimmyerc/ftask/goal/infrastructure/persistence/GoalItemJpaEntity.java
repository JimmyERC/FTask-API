package com.jimmyerc.ftask.goal.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "goal_items")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
class GoalItemJpaEntity {

	@Id
	private UUID id;

	@Column(name = "section_id", nullable = false)
	private UUID sectionId;

	@Column(name = "user_id", nullable = false, updatable = false)
	private UUID userId;

	@Column(nullable = false)
	private String title;

	@Column(name = "due_date")
	private LocalDate date;

	@Column(nullable = false)
	private boolean recurring;

	@Column(nullable = false)
	private int position;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "done_at")
	private Instant doneAt;

	@Column(name = "project_id")
	private UUID projectId;

	@Column(name = "task_id")
	private UUID taskId;

}
