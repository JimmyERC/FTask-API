-- A task without a project belongs only to its user.
ALTER TABLE tasks ALTER COLUMN project_id DROP NOT NULL;
