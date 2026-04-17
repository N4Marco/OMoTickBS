DROP TABLE IF EXISTS cinemas CASCADE;

DROP TYPE IF EXISTS cinema_status_enum;

CREATE TYPE cinema_status_enum AS ENUM (
    'DRAFT', 'PENDING', 'ACTIVE', 'MAINTENANCE', 'SUSPENDED', 'CLOSED'
);

CREATE TABLE IF NOT EXISTS cinemas (
     cinema_id      UUID                 PRIMARY KEY DEFAULT gen_random_uuid(),
     brand_id       UUID                 NOT NULL REFERENCES brands(brand_id) ON DELETE RESTRICT,
     name           VARCHAR(100)         NOT NULL,
     address        TEXT                 NOT NULL,
     province_name  VARCHAR(100)         NOT NULL,
     lat            DECIMAL(10, 8)       NOT NULL,
     long           DECIMAL(11, 8)       NOT NULL,
     status         cinema_status_enum   NOT NULL DEFAULT 'DRAFT',
     manager_id     UUID                 REFERENCES users(user_id) ON DELETE SET NULL,
     created_at     TIMESTAMPTZ          NOT NULL DEFAULT CURRENT_TIMESTAMP,
     updated_at     TIMESTAMPTZ          NOT NULL DEFAULT CURRENT_TIMESTAMP,
     submitted_at   TIMESTAMPTZ
);
