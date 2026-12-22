CREATE TABLE users (
    id                   UUID         PRIMARY KEY,
    email                VARCHAR(254) NOT NULL,
    username             VARCHAR(30)  NOT NULL,
    password_hash        VARCHAR(100) NOT NULL,
    profile_picture_path VARCHAR(255),
    email_verified       BOOLEAN      NOT NULL DEFAULT FALSE,
    timezone             VARCHAR(64)  NOT NULL,
    created_at           TIMESTAMPTZ  NOT NULL,
    updated_at           TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE pomodoro_settings (
    user_id             UUID        PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    focus_minutes       INTEGER     NOT NULL DEFAULT 25 CHECK (focus_minutes > 0),
    short_break_minutes INTEGER     NOT NULL DEFAULT 5  CHECK (short_break_minutes > 0),
    long_break_minutes  INTEGER     NOT NULL DEFAULT 15 CHECK (long_break_minutes > 0),
    long_break_interval INTEGER     NOT NULL DEFAULT 4  CHECK (long_break_interval > 0),
    auto_complete_tasks BOOLEAN     NOT NULL DEFAULT FALSE,
    updated_at          TIMESTAMPTZ NOT NULL
);
