CREATE TABLE task_templates (
	id         UUID         PRIMARY KEY,
	user_id    UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
	name       VARCHAR(100) NOT NULL,
	created_at TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_task_templates_user ON task_templates (user_id, created_at);

-- What to create when the template is applied; not linked to the tasks already created.
CREATE TABLE task_template_tasks (
	template_id         UUID         NOT NULL REFERENCES task_templates (id) ON DELETE CASCADE,
	position            INTEGER      NOT NULL CHECK (position >= 0),
	name                VARCHAR(200) NOT NULL,
	description         VARCHAR(2000),
	estimated_pomodoros INTEGER      NOT NULL CHECK (estimated_pomodoros > 0),
	PRIMARY KEY (template_id, position)
);
