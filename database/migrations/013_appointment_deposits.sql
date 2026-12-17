CREATE TABLE deposit_settings(
    id INTEGER PRIMARY KEY CHECK(id = 1),
    default_amount_minor INTEGER NOT NULL DEFAULT 100000 CHECK(default_amount_minor BETWEEN 10000 AND 100000000),
    currency TEXT NOT NULL DEFAULT 'VND' CHECK(currency = 'VND'),
    expiry_minutes INTEGER NOT NULL DEFAULT 15 CHECK(expiry_minutes BETWEEN 5 AND 1440),
    bank_bin TEXT NOT NULL DEFAULT '970436' CHECK(length(trim(bank_bin)) BETWEEN 6 AND 12),
    bank_name TEXT NOT NULL DEFAULT 'Vietcombank' CHECK(length(trim(bank_name)) BETWEEN 2 AND 100),
    account_number TEXT NOT NULL DEFAULT '1029384756' CHECK(length(trim(account_number)) BETWEEN 4 AND 34),
    account_holder TEXT NOT NULL DEFAULT 'PHONG KHAM MEDICARE' CHECK(length(trim(account_holder)) BETWEEN 2 AND 100),
    updated_at INTEGER NOT NULL DEFAULT(CAST(strftime('%s','now') AS INTEGER)) CHECK(updated_at > 0)
) STRICT;

CREATE TABLE appointment_deposits(
    id INTEGER PRIMARY KEY,
    code TEXT NOT NULL UNIQUE,
    appointment_id INTEGER NOT NULL,
    patient_id INTEGER NOT NULL,
    amount_minor INTEGER NOT NULL CHECK(amount_minor BETWEEN 10000 AND 100000000),
    currency TEXT NOT NULL DEFAULT 'VND' CHECK(currency = 'VND'),
    status TEXT NOT NULL DEFAULT 'pending' CHECK(status IN ('pending','paid','expired','cancelled','refunded')),
    provider TEXT NOT NULL DEFAULT 'vietqr_sandbox' CHECK(length(trim(provider)) > 0),
    bank_bin TEXT NOT NULL,
    bank_name TEXT NOT NULL,
    account_number TEXT NOT NULL,
    account_holder TEXT NOT NULL,
    transfer_content TEXT NOT NULL UNIQUE,
    qr_payload TEXT NOT NULL CHECK(length(qr_payload) > 20),
    request_key TEXT NOT NULL,
    provider_reference TEXT,
    refund_reason TEXT CHECK(refund_reason IS NULL OR length(refund_reason) <= 500),
    version INTEGER NOT NULL DEFAULT 0 CHECK(version >= 0),
    expires_at INTEGER NOT NULL CHECK(expires_at > created_at),
    paid_at INTEGER,
    refunded_at INTEGER,
    created_at INTEGER NOT NULL CHECK(created_at > 0),
    updated_at INTEGER NOT NULL CHECK(updated_at >= created_at),
    UNIQUE(patient_id, request_key),
    FOREIGN KEY(appointment_id, patient_id) REFERENCES appointments(id, patient_id) ON DELETE RESTRICT
) STRICT;

CREATE TABLE deposit_events(
    id INTEGER PRIMARY KEY,
    deposit_id INTEGER NOT NULL REFERENCES appointment_deposits(id) ON DELETE RESTRICT,
    event_type TEXT NOT NULL CHECK(event_type IN ('created','paid_sandbox','paid_admin','expired','cancelled','refunded')),
    actor_user_id INTEGER REFERENCES users(id) ON DELETE RESTRICT,
    detail TEXT,
    created_at INTEGER NOT NULL CHECK(created_at > 0)
) STRICT;

CREATE TRIGGER deposit_events_no_update BEFORE UPDATE ON deposit_events
BEGIN
    SELECT RAISE(ABORT, 'deposit_events is append-only');
END;

CREATE TRIGGER deposit_events_no_delete BEFORE DELETE ON deposit_events
BEGIN
    SELECT RAISE(ABORT, 'deposit_events is append-only');
END;

CREATE INDEX ix_deposits_patient_created ON appointment_deposits(patient_id, created_at DESC, id DESC);
CREATE INDEX ix_deposits_appointment_status ON appointment_deposits(appointment_id, status, id DESC);
CREATE INDEX ix_deposits_status_expires ON appointment_deposits(status, expires_at);
CREATE INDEX ix_deposit_events_deposit ON deposit_events(deposit_id, id);
