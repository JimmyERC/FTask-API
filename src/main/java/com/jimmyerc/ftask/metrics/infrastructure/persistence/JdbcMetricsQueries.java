package com.jimmyerc.ftask.metrics.infrastructure.persistence;

import com.jimmyerc.ftask.metrics.domain.model.FinishEstimate;
import com.jimmyerc.ftask.metrics.domain.model.Metrics;
import com.jimmyerc.ftask.metrics.domain.model.Period;
import com.jimmyerc.ftask.metrics.domain.model.Timeline;
import com.jimmyerc.ftask.metrics.domain.port.MetricsQueries;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** One round trip; the aggregates come straight from PostgreSQL. */
@Repository
class JdbcMetricsQueries implements MetricsQueries {

	private static final String SQL = """
			SELECT
				(SELECT count(*) FROM pomodoro_sessions s
					WHERE s.user_id = :userId AND s.status = 'COMPLETED'
					AND s.started_at >= :from AND s.started_at < :to) AS completed_pomodoros,
				(SELECT coalesce(sum(extract(epoch FROM s.ended_at - s.started_at)), 0)::bigint FROM pomodoro_sessions s
					WHERE s.user_id = :userId
					AND s.started_at >= :from AND s.started_at < :to) AS focus_seconds,
				(SELECT count(*) FROM tasks t
					WHERE t.user_id = :userId AND t.deleted_at IS NULL AND t.status = 'COMPLETED'
					AND t.completed_at >= :from AND t.completed_at < :to) AS completed_tasks,
				(SELECT count(*) FROM projects p
					WHERE p.user_id = :userId AND p.deleted_at IS NULL AND p.status = 'COMPLETED'
					AND p.completed_at >= :from AND p.completed_at < :to) AS completed_projects,
				(SELECT count(*) FROM projects p
					WHERE p.user_id = :userId AND p.deleted_at IS NULL
					AND p.status = 'IN_PROGRESS') AS in_progress_projects
			""";

	private static final String TIMELINE_SQL = """
			SELECT date_trunc(:step, s.started_at AT TIME ZONE :zone)::date AS step_start,
				count(*) FILTER (WHERE s.status = 'COMPLETED') AS completed_pomodoros,
				sum(extract(epoch FROM s.ended_at - s.started_at))::bigint AS focus_seconds
			FROM pomodoro_sessions s
			WHERE s.user_id = :userId AND s.started_at >= :from AND s.started_at < :to
			GROUP BY step_start
			""";

	private static final String REMAINING_SQL = """
			SELECT count(*) AS pending_tasks,
				coalesce(sum(greatest(0, t.estimated_pomodoros - t.completed_pomodoros)), 0) AS remaining_pomodoros
			FROM tasks t
			WHERE t.user_id = :userId AND t.deleted_at IS NULL AND t.status <> 'COMPLETED'
				AND (CAST(:projectId AS uuid) IS NULL OR t.project_id = :projectId)
			""";

	private final NamedParameterJdbcTemplate jdbc;

	JdbcMetricsQueries(NamedParameterJdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public Metrics forUser(UUID userId, Period.Range range) {
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("userId", userId)
				.addValue("from", Timestamp.from(range.from()))
				.addValue("to", Timestamp.from(range.to()));
		return jdbc.queryForObject(SQL, params, (rs, row) -> new Metrics(rs.getLong("completed_pomodoros"),
				rs.getLong("focus_seconds"), rs.getLong("completed_tasks"), rs.getLong("completed_projects"),
				rs.getLong("in_progress_projects")));
	}

	@Override
	public Map<LocalDate, Timeline.Focus> focusByStep(UUID userId, Period.Range range,
			Timeline.Granularity granularity, ZoneId zone) {
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("userId", userId)
				.addValue("from", Timestamp.from(range.from()))
				.addValue("to", Timestamp.from(range.to()))
				.addValue("step", granularity.name().toLowerCase(Locale.ROOT))
				.addValue("zone", zone.getId());
		Map<LocalDate, Timeline.Focus> focused = new HashMap<>();
		jdbc.query(TIMELINE_SQL, params, rs -> {
			focused.put(rs.getObject("step_start", LocalDate.class),
					new Timeline.Focus(rs.getLong("completed_pomodoros"), rs.getLong("focus_seconds")));
		});
		return focused;
	}

	@Override
	public FinishEstimate.RemainingWork remainingWork(UUID userId, UUID projectId) {
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("userId", userId)
				.addValue("projectId", projectId, Types.OTHER);
		return jdbc.queryForObject(REMAINING_SQL, params, (rs, row) -> new FinishEstimate.RemainingWork(
				rs.getInt("pending_tasks"), rs.getInt("remaining_pomodoros")));
	}

}
