package com.jimmyerc.ftask.project.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.jimmyerc.ftask.shared.domain.exception.ConflictException;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProjectTest {

	private static final Instant NOW = Instant.parse("2026-12-21T12:00:00Z");

	private final Project project = Project.create(UUID.randomUUID(), "FTask", null, NOW);

	@Test
	void completingSetsTheCompletionTime() {
		project.complete(NOW.plusSeconds(60));

		assertThat(project.getStatus()).isEqualTo(ProjectStatus.COMPLETED);
		assertThat(project.getCompletedAt()).isEqualTo(NOW.plusSeconds(60));
	}

	@Test
	void cannotBeCompletedTwice() {
		project.complete(NOW);

		assertThatThrownBy(() -> project.complete(NOW)).isInstanceOf(ConflictException.class);
	}

	@Test
	void reopensInProgressWhenItHasPomodoros() {
		project.complete(NOW);

		project.reopen(true, NOW);

		assertThat(project.getStatus()).isEqualTo(ProjectStatus.IN_PROGRESS);
		assertThat(project.getCompletedAt()).isNull();
	}

	@Test
	void reopensPendingWithoutPomodoros() {
		project.complete(NOW);

		project.reopen(false, NOW);

		assertThat(project.getStatus()).isEqualTo(ProjectStatus.PENDING);
	}

	@Test
	void onlyACompletedProjectCanBeReopened() {
		assertThatThrownBy(() -> project.reopen(false, NOW)).isInstanceOf(ConflictException.class);
	}

}
