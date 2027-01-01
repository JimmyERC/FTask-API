-- Where each user is on the way to the long break. It is apart from pomodoro_sessions, so
-- restarting it never touches the history or the metrics. No row means a new cycle.
CREATE TABLE pomodoro_cycles (
	user_id           UUID        PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
	completed         INTEGER     NOT NULL DEFAULT 0 CHECK (completed >= 0),
	last_completed_at TIMESTAMPTZ
);
