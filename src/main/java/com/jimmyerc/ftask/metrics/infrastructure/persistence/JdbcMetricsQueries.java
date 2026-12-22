package com.jimmyerc.ftask.metrics.infrastructure.persistence;

import com.jimmyerc.ftask.metrics.domain.model.Metrics;
import com.jimmyerc.ftask.metrics.domain.model.Period;
import com.jimmyerc.ftask.metrics.domain.port.MetricsQueries;
import java.sql.Timestamp;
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

}
