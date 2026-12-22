-- Set only while a task is completed because its project was, so reopening the
-- project can put the task back as it was. NULL otherwise.
ALTER TABLE tasks
	ADD COLUMN status_before_project_completion VARCHAR(20)
		CHECK (status_before_project_completion IN ('PENDING', 'IN_PROGRESS'));
