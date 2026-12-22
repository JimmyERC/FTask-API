-- The frontend starts breaks and focus sessions on its own when these are on.
ALTER TABLE pomodoro_settings
	ADD COLUMN auto_start_breaks BOOLEAN NOT NULL DEFAULT FALSE,
	ADD COLUMN auto_start_focus  BOOLEAN NOT NULL DEFAULT FALSE;

-- Times go up to 5 hours; a long break every 1 to 10 focus sessions.
ALTER TABLE pomodoro_settings
	ADD CONSTRAINT ck_pomodoro_settings_focus_max       CHECK (focus_minutes <= 300),
	ADD CONSTRAINT ck_pomodoro_settings_short_break_max CHECK (short_break_minutes <= 300),
	ADD CONSTRAINT ck_pomodoro_settings_long_break_max  CHECK (long_break_minutes <= 300),
	ADD CONSTRAINT ck_pomodoro_settings_interval_max    CHECK (long_break_interval <= 10);
