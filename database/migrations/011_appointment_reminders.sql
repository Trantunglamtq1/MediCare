CREATE TABLE appointment_reminder_settings(
    user_id INTEGER PRIMARY KEY REFERENCES users(id) ON DELETE RESTRICT,
    enabled INTEGER NOT NULL DEFAULT 0 CHECK(enabled IN (0,1)),
    timezone TEXT NOT NULL DEFAULT 'UTC' CHECK(length(trim(timezone))>0),
    lead_minutes INTEGER NOT NULL DEFAULT 1440 CHECK(lead_minutes BETWEEN 5 AND 10080),
    updated_at INTEGER NOT NULL CHECK(updated_at>0)
) STRICT;

CREATE TABLE appointment_reminders(
    id INTEGER PRIMARY KEY,
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    source_type TEXT NOT NULL CHECK(source_type IN ('appointment','follow_up')),
    source_id INTEGER NOT NULL CHECK(source_id>0),
    source_starts_at INTEGER NOT NULL CHECK(source_starts_at>0),
    reminder_at INTEGER NOT NULL,
    timezone TEXT NOT NULL CHECK(length(trim(timezone))>0),
    lead_minutes INTEGER NOT NULL CHECK(lead_minutes BETWEEN 5 AND 10080),
    dedup_key TEXT NOT NULL UNIQUE,
    status TEXT NOT NULL DEFAULT 'scheduled' CHECK(status IN ('scheduled','enqueued','cancelled')),
    notification_id INTEGER,
    created_at INTEGER NOT NULL CHECK(created_at>0),
    updated_at INTEGER NOT NULL CHECK(updated_at>0),
    cancelled_at INTEGER,
    UNIQUE(user_id,source_type,source_id,source_starts_at,lead_minutes),
    CHECK(cancelled_at IS NULL OR cancelled_at>=created_at)
) STRICT;

ALTER TABLE notifications ADD COLUMN cancelled_at INTEGER;

CREATE INDEX ix_appointment_reminders_user_time ON appointment_reminders(user_id,reminder_at,id);
CREATE INDEX ix_appointment_reminders_source ON appointment_reminders(user_id,source_type,source_id,status);
CREATE INDEX ix_appointment_reminders_due ON appointment_reminders(status,reminder_at,id);
CREATE INDEX ix_notifications_active_queue ON notifications(status,cancelled_at,scheduled_at);
