ALTER TABLE encounters ADD COLUMN status TEXT NOT NULL DEFAULT 'draft' CHECK(status IN ('draft','completed'));
ALTER TABLE encounters ADD COLUMN version INTEGER NOT NULL DEFAULT 0 CHECK(version>=0);
ALTER TABLE encounters ADD COLUMN diagnosis_notes TEXT;
ALTER TABLE encounters ADD COLUMN observations_notes TEXT;
CREATE TABLE encounter_revisions(
 id INTEGER PRIMARY KEY, encounter_id INTEGER NOT NULL REFERENCES encounters(id) ON DELETE RESTRICT,
 version INTEGER NOT NULL, chief_complaint TEXT, examination_notes TEXT, treatment_notes TEXT,
 diagnosis_notes TEXT, observations_notes TEXT,
 recorded_by INTEGER NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
 created_at INTEGER NOT NULL DEFAULT(CAST(strftime('%s','now') AS INTEGER)), UNIQUE(encounter_id,version)
) STRICT;
