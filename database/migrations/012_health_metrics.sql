CREATE TABLE health_metrics(
    id INTEGER PRIMARY KEY,
    patient_id INTEGER NOT NULL REFERENCES patients(id) ON DELETE RESTRICT,
    metric_type TEXT NOT NULL CHECK(metric_type IN ('weight','height','heart_rate','blood_pressure','blood_glucose')),
    value_primary REAL NOT NULL CHECK(value_primary=value_primary),
    value_secondary REAL,
    unit TEXT NOT NULL CHECK(unit IN ('kg','cm','bpm','mmHg','mmol/L')),
    measured_at INTEGER NOT NULL CHECK(measured_at>0),
    note TEXT CHECK(note IS NULL OR length(note)<=1000),
    version INTEGER NOT NULL DEFAULT 0 CHECK(version>=0),
    visible INTEGER NOT NULL DEFAULT 1 CHECK(visible IN (0,1)),
    created_at INTEGER NOT NULL CHECK(created_at>0),
    updated_at INTEGER NOT NULL CHECK(updated_at>=created_at),
    CHECK((metric_type='weight' AND unit='kg' AND value_secondary IS NULL)
       OR (metric_type='height' AND unit='cm' AND value_secondary IS NULL)
       OR (metric_type='heart_rate' AND unit='bpm' AND value_secondary IS NULL)
       OR (metric_type='blood_pressure' AND unit='mmHg' AND value_secondary IS NOT NULL)
       OR (metric_type='blood_glucose' AND unit='mmol/L' AND value_secondary IS NULL))
) STRICT;

CREATE TABLE health_metric_revisions(
    id INTEGER PRIMARY KEY,
    metric_id INTEGER NOT NULL REFERENCES health_metrics(id) ON DELETE RESTRICT,
    version INTEGER NOT NULL CHECK(version>=0),
    action TEXT NOT NULL CHECK(action IN ('created','updated','hidden')),
    metric_type TEXT NOT NULL CHECK(metric_type IN ('weight','height','heart_rate','blood_pressure','blood_glucose')),
    value_primary REAL NOT NULL CHECK(value_primary=value_primary),
    value_secondary REAL,
    unit TEXT NOT NULL CHECK(unit IN ('kg','cm','bpm','mmHg','mmol/L')),
    measured_at INTEGER NOT NULL CHECK(measured_at>0),
    note TEXT CHECK(note IS NULL OR length(note)<=1000),
    recorded_by INTEGER NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    recorded_at INTEGER NOT NULL CHECK(recorded_at>0),
    UNIQUE(metric_id,version,action),
    CHECK((metric_type='blood_pressure') = (value_secondary IS NOT NULL))
) STRICT;

CREATE INDEX ix_health_metrics_patient_time ON health_metrics(patient_id,visible,measured_at DESC,id DESC);
CREATE INDEX ix_health_metrics_patient_type_time ON health_metrics(patient_id,metric_type,visible,measured_at DESC,id DESC);
CREATE INDEX ix_health_metric_revisions_metric ON health_metric_revisions(metric_id,version,id);
