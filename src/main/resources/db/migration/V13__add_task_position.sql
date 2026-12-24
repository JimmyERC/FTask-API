-- Order inside its project, or among the tasks without a project, chosen by the user.
-- The default only covers a previous version of the API still running during a deployment.
ALTER TABLE tasks ADD COLUMN position INTEGER NOT NULL DEFAULT 0 CHECK (position >= 0);

-- Until now they were listed in creation order.
UPDATE tasks t
SET position = ordered.position
FROM (
	SELECT id, row_number() OVER (PARTITION BY user_id, project_id ORDER BY created_at, id) - 1 AS position
	FROM tasks
	WHERE deleted_at IS NULL
) ordered
WHERE ordered.id = t.id;
