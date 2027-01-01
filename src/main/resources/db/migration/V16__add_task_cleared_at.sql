-- A completed task the user took out of the lists. Unlike a deleted one, it still counts for
-- the metrics and for the Pomodoros of its project.
ALTER TABLE tasks ADD COLUMN cleared_at TIMESTAMPTZ;
