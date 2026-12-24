CREATE TABLE week_items (
	id         UUID         PRIMARY KEY,
	user_id    UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
	title      VARCHAR(200) NOT NULL,
	due_date   DATE,
	category   VARCHAR(20)  NOT NULL CHECK (category IN ('GENERAL', 'ESSENTIAL', 'NOT_ESSENTIAL')),
	-- Order inside its category, chosen by the user.
	position   INTEGER      NOT NULL CHECK (position >= 0),
	created_at TIMESTAMPTZ  NOT NULL,
	-- NULL while pending. Done items leave the week on Sunday at midnight and are deleted a week later.
	done_at    TIMESTAMPTZ
);

CREATE INDEX idx_week_items_user ON week_items (user_id, category, position);
