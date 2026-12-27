CREATE TABLE habits (
    id            TEXT PRIMARY KEY,
    created_at    BIGINT NOT NULL,
    updated_at    BIGINT NOT NULL,
    deleted_at    BIGINT,
    name          TEXT NOT NULL,
    schedule_type TEXT NOT NULL DEFAULT 'DAILY',
    schedule_days TEXT NOT NULL DEFAULT '',
    sort_order    INTEGER NOT NULL DEFAULT 0
);

CREATE INDEX habits_updated_at ON habits (updated_at);

CREATE TABLE habit_completions (
    id              TEXT PRIMARY KEY,
    created_at      BIGINT NOT NULL,
    updated_at      BIGINT NOT NULL,
    deleted_at      BIGINT,
    habit_id        TEXT NOT NULL,
    completion_date TEXT NOT NULL
);

CREATE INDEX habit_completions_updated_at ON habit_completions (updated_at);
CREATE INDEX habit_completions_habit_date ON habit_completions (habit_id, completion_date);
