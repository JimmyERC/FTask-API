-- An item converted into a task or a project stays in its list and follows it.
ALTER TABLE week_items
	ADD COLUMN project_id UUID REFERENCES projects (id) ON DELETE SET NULL,
	ADD COLUMN task_id    UUID REFERENCES tasks (id) ON DELETE SET NULL,
	ADD CONSTRAINT week_items_single_link CHECK (project_id IS NULL OR task_id IS NULL);

ALTER TABLE goal_items
	ADD COLUMN project_id UUID REFERENCES projects (id) ON DELETE SET NULL,
	ADD COLUMN task_id    UUID REFERENCES tasks (id) ON DELETE SET NULL,
	ADD CONSTRAINT goal_items_single_link CHECK (project_id IS NULL OR task_id IS NULL);

CREATE INDEX idx_week_items_project ON week_items (project_id) WHERE project_id IS NOT NULL;
CREATE INDEX idx_week_items_task ON week_items (task_id) WHERE task_id IS NOT NULL;
CREATE INDEX idx_goal_items_project ON goal_items (project_id) WHERE project_id IS NOT NULL;
CREATE INDEX idx_goal_items_task ON goal_items (task_id) WHERE task_id IS NOT NULL;
