-- Doctor-entered follow-up advice. It does not reserve an appointment slot.
CREATE TABLE follow_up_orders(
    id INTEGER PRIMARY KEY,
    code TEXT NOT NULL UNIQUE,
    encounter_id INTEGER NOT NULL,
    patient_id INTEGER NOT NULL,
    doctor_id INTEGER NOT NULL REFERENCES doctors(id) ON DELETE RESTRICT,
    starts_at INTEGER NOT NULL CHECK(starts_at>0),
    ends_at INTEGER NOT NULL CHECK(ends_at>starts_at),
    notes TEXT NOT NULL CHECK(length(trim(notes))>0 AND length(notes)<=2000),
    created_at INTEGER NOT NULL DEFAULT(CAST(strftime('%s','now') AS INTEGER)),
    UNIQUE(id,patient_id),
    FOREIGN KEY(encounter_id,patient_id) REFERENCES encounters(id,patient_id) ON DELETE RESTRICT
) STRICT;

CREATE INDEX ix_follow_up_orders_doctor_time ON follow_up_orders(doctor_id,starts_at,id);
CREATE INDEX ix_follow_up_orders_patient_time ON follow_up_orders(patient_id,starts_at,id);
