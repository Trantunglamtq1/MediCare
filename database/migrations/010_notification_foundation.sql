CREATE TABLE notification_preferences(
    user_id INTEGER PRIMARY KEY REFERENCES users(id) ON DELETE RESTRICT,
    in_app_enabled INTEGER NOT NULL DEFAULT 1 CHECK(in_app_enabled IN (0,1)),
    push_enabled INTEGER NOT NULL DEFAULT 0 CHECK(push_enabled IN (0,1)),
    email_enabled INTEGER NOT NULL DEFAULT 0 CHECK(email_enabled IN (0,1)),
    sms_enabled INTEGER NOT NULL DEFAULT 0 CHECK(sms_enabled IN (0,1)),
    updated_at INTEGER NOT NULL CHECK(updated_at>0)
) STRICT;

CREATE TABLE notification_devices(
    id INTEGER PRIMARY KEY,
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    platform TEXT NOT NULL CHECK(platform IN ('android','ios','web')),
    token_digest TEXT NOT NULL CHECK(length(token_digest)=64 AND token_digest NOT GLOB '*[^0-9a-f]*'),
    active INTEGER NOT NULL DEFAULT 1 CHECK(active IN (0,1)),
    created_at INTEGER NOT NULL CHECK(created_at>0),
    last_seen_at INTEGER NOT NULL CHECK(last_seen_at>0),
    revoked_at INTEGER,
    UNIQUE(user_id,token_digest),
    CHECK(revoked_at IS NULL OR revoked_at>=created_at)
) STRICT;

ALTER TABLE notifications ADD COLUMN dedup_key TEXT;
ALTER TABLE notifications ADD COLUMN provider_reference TEXT;
ALTER TABLE notifications ADD COLUMN last_error TEXT;
ALTER TABLE notifications ADD COLUMN updated_at INTEGER NOT NULL DEFAULT 0;

CREATE UNIQUE INDEX ux_notifications_dedup_key ON notifications(dedup_key) WHERE dedup_key IS NOT NULL;
CREATE INDEX ix_notification_devices_user ON notification_devices(user_id,active);
CREATE INDEX ix_notifications_dedup_key ON notifications(dedup_key);
