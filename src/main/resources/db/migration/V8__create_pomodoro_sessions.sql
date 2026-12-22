-- Focus sessions only (breaks are not recorded). They stay when their task or project is
-- soft-deleted, so the metrics keep the history.
CREATE TABLE pomodoro_sessions (
	id         UUID        PRIMARY KEY,
	user_id    UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
	task_id    UUID        NOT NULL REFERENCES tasks (id) ON DELETE CASCADE,
	started_at TIMESTAMPTZ NOT NULL,
	ended_at   TIMESTAMPTZ NOT NULL,
	status     VARCHAR(20) NOT NULL CHECK (status IN ('COMPLETED', 'INTERRUPTED')),
	created_at TIMESTAMPTZ NOT NULL,
	CONSTRAINT ck_pomodoro_sessions_order CHECK (ended_at > started_at)
);

-- Metrics read the sessions of a user by period.
CREATE INDEX idx_pomodoro_sessions_user_started ON pomodoro_sessions (user_id, started_at);
CREATE INDEX idx_pomodoro_sessions_task_started ON pomodoro_sessions (task_id, started_at DESC);
