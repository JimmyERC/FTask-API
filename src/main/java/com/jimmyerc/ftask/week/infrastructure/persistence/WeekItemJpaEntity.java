package com.jimmyerc.ftask.week.infrastructure.persistence;

import com.jimmyerc.ftask.week.domain.model.WeekCategory;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
@Table(name = "week_items")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
class WeekItemJpaEntity {

	@Id
	private UUID id;

	@Column(name = "user_id", nullable = false, updatable = false)
	private UUID userId;

	@Column(nullable = false)
	private String title;

	@Column(name = "due_date")
	private LocalDate date;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private WeekCategory category;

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
