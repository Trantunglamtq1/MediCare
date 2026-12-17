-- Persistent, bounded fixed-window login reservation for the single backend instance.
CREATE TABLE login_attempts(
    attempt_key TEXT PRIMARY KEY NOT NULL,
    started_at INTEGER NOT NULL CHECK(started_at>=0),
    attempts INTEGER NOT NULL CHECK(attempts>0)
) STRICT;
CREATE INDEX ix_login_attempts_started_at ON login_attempts(started_at);
