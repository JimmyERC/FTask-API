-- "X things I want to do in X year": the first X is the number of items, never stored.
CREATE TABLE goal_lists (
	id         UUID        PRIMARY KEY,
	user_id    UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
	year       INTEGER     NOT NULL CHECK (year BETWEEN 2000 AND 2100),
	created_at TIMESTAMPTZ NOT NULL,
	UNIQUE (user_id, year)
);

CREATE TABLE goal_sections (
	id         UUID         PRIMARY KEY,
	list_id    UUID         NOT NULL REFERENCES goal_lists (id) ON DELETE CASCADE,
	-- Copied from the list: ownership checks without a join.
	user_id    UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
	-- Set on subsections; only one level (checked by the application).
	parent_id  UUID         REFERENCES goal_sections (id) ON DELETE CASCADE,
	name       VARCHAR(100) NOT NULL,
	icon       VARCHAR(50),
	position   INTEGER      NOT NULL CHECK (position >= 0),
	created_at TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_goal_sections_list ON goal_sections (list_id, position);
CREATE INDEX idx_goal_sections_parent ON goal_sections (parent_id);

CREATE TABLE goal_items (
	id         UUID         PRIMARY KEY,
	section_id UUID         NOT NULL REFERENCES goal_sections (id) ON DELETE CASCADE,
	user_id    UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
	title      VARCHAR(200) NOT NULL,
	due_date   DATE,
	-- Recurring items are copied to the next year's list.
	recurring  BOOLEAN      NOT NULL DEFAULT FALSE,
	position   INTEGER      NOT NULL CHECK (position >= 0),
	created_at TIMESTAMPTZ  NOT NULL,
	done_at    TIMESTAMPTZ
);

CREATE INDEX idx_goal_items_section ON goal_items (section_id, position);
CREATE INDEX idx_goal_items_user ON goal_items (user_id);
