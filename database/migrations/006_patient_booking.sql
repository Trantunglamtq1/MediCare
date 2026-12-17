ALTER TABLE appointments ADD COLUMN version INTEGER NOT NULL DEFAULT 0 CHECK(version>=0);
CREATE TABLE booking_requests(
 id INTEGER PRIMARY KEY,
 patient_id INTEGER NOT NULL REFERENCES patients(id) ON DELETE RESTRICT,
 request_key TEXT NOT NULL CHECK(length(request_key) BETWEEN 8 AND 100),
 request_hash TEXT NOT NULL CHECK(length(request_hash)=64),
 appointment_id INTEGER NOT NULL UNIQUE,
 created_at INTEGER NOT NULL DEFAULT(CAST(strftime('%s','now') AS INTEGER)),
 UNIQUE(patient_id,request_key),
 FOREIGN KEY(appointment_id,patient_id) REFERENCES appointments(id,patient_id) ON DELETE RESTRICT
) STRICT;
CREATE INDEX ix_booking_requests_patient_key ON booking_requests(patient_id,request_key);
