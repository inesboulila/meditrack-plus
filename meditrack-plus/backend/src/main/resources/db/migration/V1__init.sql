CREATE TABLE users (
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name     VARCHAR(120) NOT NULL,
    created_at    TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE appointments (
    id           BIGSERIAL PRIMARY KEY,
    user_id      BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title        VARCHAR(160) NOT NULL,
    doctor       VARCHAR(120),
    location     VARCHAR(200),
    notes        TEXT,
    scheduled_at TIMESTAMP NOT NULL
);
CREATE INDEX idx_appointments_user ON appointments(user_id, scheduled_at);

CREATE TABLE medications (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name        VARCHAR(160) NOT NULL,
    dosage      VARCHAR(80),
    notes       TEXT,
    time_of_day TIME NOT NULL,
    start_date  DATE NOT NULL,
    end_date    DATE,
    active      BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE INDEX idx_medications_user ON medications(user_id);

CREATE TABLE health_records (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    type        VARCHAR(20) NOT NULL,   -- WEIGHT | HEIGHT | GLUCOSE
    value       DOUBLE PRECISION NOT NULL,
    unit        VARCHAR(20) NOT NULL,
    recorded_at TIMESTAMP NOT NULL,
    note        VARCHAR(255)
);
CREATE INDEX idx_records_user_type ON health_records(user_id, type, recorded_at);
