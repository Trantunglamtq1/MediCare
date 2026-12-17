ALTER TABLE prescriptions ADD COLUMN version INTEGER NOT NULL DEFAULT 0 CHECK(version>=0);
ALTER TABLE prescriptions ADD COLUMN cancelled_reason TEXT;
CREATE TABLE prescription_revisions(
 id INTEGER PRIMARY KEY, prescription_id INTEGER NOT NULL REFERENCES prescriptions(id) ON DELETE RESTRICT,
 version INTEGER NOT NULL, status TEXT NOT NULL, notes TEXT, recorded_by INTEGER NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
 reason TEXT, created_at INTEGER NOT NULL DEFAULT(CAST(strftime('%s','now') AS INTEGER)), UNIQUE(prescription_id,version)
) STRICT;
