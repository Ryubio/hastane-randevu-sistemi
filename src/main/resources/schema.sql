-- Hastane Randevu Yönetim Sistemi - İlişkisel veritabanı şeması (SQLite)

CREATE TABLE IF NOT EXISTS users (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    username      TEXT    NOT NULL UNIQUE,
    password_hash TEXT    NOT NULL,
    role          TEXT    NOT NULL CHECK (role IN ('PATIENT', 'DOCTOR', 'STAFF')),
    first_name    TEXT    NOT NULL,
    last_name     TEXT    NOT NULL,
    email         TEXT    UNIQUE,
    phone         TEXT,
    active        INTEGER NOT NULL DEFAULT 1,
    created_at    TEXT    NOT NULL DEFAULT (datetime('now', 'localtime'))
);

CREATE TABLE IF NOT EXISTS patients (
    user_id    INTEGER PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    patient_no TEXT    NOT NULL UNIQUE,
    birth_date TEXT,
    gender     TEXT,
    address    TEXT
);

CREATE TABLE IF NOT EXISTS staff (
    user_id    INTEGER PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    department TEXT
);

CREATE TABLE IF NOT EXISTS branches (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    name         TEXT    NOT NULL UNIQUE,
    slot_minutes INTEGER CHECK (slot_minutes IS NULL OR slot_minutes BETWEEN 5 AND 120)
);

CREATE TABLE IF NOT EXISTS polyclinics (
    id        INTEGER PRIMARY KEY AUTOINCREMENT,
    name      TEXT    NOT NULL,
    branch_id INTEGER NOT NULL REFERENCES branches (id),
    location  TEXT,
    UNIQUE (name, branch_id)
);

CREATE TABLE IF NOT EXISTS doctors (
    user_id       INTEGER PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    branch_id     INTEGER NOT NULL REFERENCES branches (id),
    polyclinic_id INTEGER REFERENCES polyclinics (id),
    title         TEXT,
    slot_minutes  INTEGER CHECK (slot_minutes IS NULL OR slot_minutes BETWEEN 5 AND 120)
);

CREATE TABLE IF NOT EXISTS working_hours (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    doctor_id   INTEGER NOT NULL REFERENCES doctors (user_id) ON DELETE CASCADE,
    day_of_week INTEGER NOT NULL CHECK (day_of_week BETWEEN 1 AND 7),
    start_time  TEXT    NOT NULL,
    end_time    TEXT    NOT NULL,
    CHECK (start_time < end_time)
);

CREATE TABLE IF NOT EXISTS appointments (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    patient_id INTEGER NOT NULL REFERENCES patients (user_id),
    doctor_id  INTEGER NOT NULL REFERENCES doctors (user_id),
    appt_date  TEXT    NOT NULL,
    start_time TEXT    NOT NULL,
    end_time   TEXT    NOT NULL,
    status     TEXT    NOT NULL CHECK (status IN ('SCHEDULED', 'ARRIVED', 'COMPLETED', 'NO_SHOW', 'CANCELLED')),
    note       TEXT,
    created_at TEXT    NOT NULL DEFAULT (datetime('now', 'localtime')),
    updated_at TEXT    NOT NULL DEFAULT (datetime('now', 'localtime')),
    CHECK (start_time < end_time)
);

CREATE INDEX IF NOT EXISTS idx_appt_doctor_date ON appointments (doctor_id, appt_date);
CREATE INDEX IF NOT EXISTS idx_appt_patient ON appointments (patient_id);

CREATE TABLE IF NOT EXISTS notifications (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id    INTEGER NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    message    TEXT    NOT NULL,
    is_read    INTEGER NOT NULL DEFAULT 0,
    created_at TEXT    NOT NULL DEFAULT (datetime('now', 'localtime'))
);

CREATE TABLE IF NOT EXISTS audit_log (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    appointment_id INTEGER,
    event_type     TEXT    NOT NULL,
    actor_user_id  INTEGER,
    description    TEXT    NOT NULL,
    created_at     TEXT    NOT NULL DEFAULT (datetime('now', 'localtime'))
);

CREATE TABLE IF NOT EXISTS settings (
    key   TEXT PRIMARY KEY,
    value TEXT NOT NULL
);
