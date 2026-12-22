CREATE TABLE projects (
	id           UUID          PRIMARY KEY,
	user_id      UUID          NOT NULL REFERENCES users (id) ON DELETE CASCADE,
	name         VARCHAR(100)  NOT NULL,
	description  VARCHAR(1000),
	status       VARCHAR(20)   NOT NULL CHECK (status IN ('PENDING', 'IN_PROGRESS', 'COMPLETED')),
	created_at   TIMESTAMPTZ   NOT NULL,
	updated_at   TIMESTAMPTZ   NOT NULL,
	-- Metrics count projects completed per period.
	completed_at TIMESTAMPTZ,
	-- Soft delete: deleted projects are hidden for good (no restore).
	deleted_at   TIMESTAMPTZ
);

CREATE INDEX idx_projects_user_active ON projects (user_id, updated_at DESC) WHERE deleted_at IS NULL;
