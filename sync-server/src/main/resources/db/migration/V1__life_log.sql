CREATE TABLE life_log_entries (
    id          TEXT PRIMARY KEY,
    created_at  BIGINT NOT NULL,
    updated_at  BIGINT NOT NULL,
    deleted_at  BIGINT,
    entry_date  TEXT NOT NULL,
    title       TEXT NOT NULL DEFAULT '',
    body        TEXT NOT NULL DEFAULT '',
    mood        TEXT,
    tags        TEXT NOT NULL DEFAULT '',
    entry_type  TEXT NOT NULL DEFAULT 'NOTE'
);

CREATE INDEX life_log_entries_updated_at ON life_log_entries (updated_at);
