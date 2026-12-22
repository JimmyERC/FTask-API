package com.jimmyerc.ftask.metrics.application;

import com.jimmyerc.ftask.metrics.domain.model.FinishEstimate;
import com.jimmyerc.ftask.metrics.domain.port.MetricsQueries;
import com.jimmyerc.ftask.pomodoro.application.PomodoroSettingsUseCase;
import com.jimmyerc.ftask.pomodoro.domain.model.PomodoroSettings;
import com.jimmyerc.ftask.project.domain.exception.ProjectNotFoundException;
import com.jimmyerc.ftask.project.domain.port.ProjectRepository;
import com.jimmyerc.ftask.user.domain.exception.UserNotFoundException;
import com.jimmyerc.ftask.user.domain.port.UserRepository;
import java.time.Clock;
import java.time.ZoneId;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EstimateFinishUseCase {

	private final MetricsQueries queries;
	private final PomodoroSettingsUseCase settings;
	private final ProjectRepository projects;
	private final UserRepository users;
	private final Clock clock;

	public EstimateFinishUseCase(MetricsQueries queries, PomodoroSettingsUseCase settings,
			ProjectRepository projects, UserRepository users, Clock clock) {
		this.queries = queries;
		this.settings = settings;
		this.projects = projects;
		this.users = users;
		this.clock = clock;
	}

	/** @param projectId null for every unfinished task of the user */
	@Transactional
	public Result estimate(UUID userId, UUID projectId) {
		if (projectId != null && projects.findByIdAndUserId(projectId, userId).isEmpty()) {
			throw new ProjectNotFoundException();
		}
		ZoneId zone = users.findById(userId).orElseThrow(UserNotFoundException::new).getTimezone();
		PomodoroSettings timer = settings.get(userId);
		FinishEstimate estimate = FinishEstimate.calculate(queries.remainingWork(userId, projectId),
				new FinishEstimate.Timer(timer.getFocusMinutes(), timer.getShortBreakMinutes(),
						timer.getLongBreakMinutes(), timer.getLongBreakInterval()),
				clock.instant());
		return new Result(estimate, zone);
	}

	public record Result(FinishEstimate estimate, ZoneId timezone) {
	}

}
