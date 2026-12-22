CREATE TABLE tasks (
	id                  UUID          PRIMARY KEY,
	project_id          UUID          NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
	-- Copied from the project: ownership checks and metrics without a join.
	user_id             UUID          NOT NULL REFERENCES users (id) ON DELETE CASCADE,
	name                VARCHAR(200)  NOT NULL,
	description         VARCHAR(2000),
	estimated_pomodoros INTEGER       NOT NULL CHECK (estimated_pomodoros > 0),
	-- May exceed the estimate.
	completed_pomodoros INTEGER       NOT NULL DEFAULT 0 CHECK (completed_pomodoros >= 0),
	status              VARCHAR(20)   NOT NULL CHECK (status IN ('PENDING', 'IN_PROGRESS', 'COMPLETED')),
	created_at          TIMESTAMPTZ   NOT NULL,
	updated_at          TIMESTAMPTZ   NOT NULL,
	completed_at        TIMESTAMPTZ,
	deleted_at          TIMESTAMPTZ
);

CREATE INDEX idx_tasks_project_active ON tasks (project_id, created_at) WHERE deleted_at IS NULL;
CREATE INDEX idx_tasks_user_active ON tasks (user_id, created_at) WHERE deleted_at IS NULL;
