-- ==============================================================================
-- V3: Tổ chức — brands, cinemas, cinema_verification_documents
--     + FK bổ sung cho user_role_scopes (brand_id, cinema_id)
-- ==============================================================================

-- ─── Enums ────────────────────────────────────────────────────────────────────
CREATE TYPE cinema_status_enum AS ENUM (
    'PENDING',
    'ACTIVE',
    'MAINTENANCE',
    'SUSPENDED',
    'CLOSED'
);

CREATE TYPE verification_status_enum AS ENUM (
    'PENDING',
    'VERIFIED',
    'REJECTED'
);

CREATE TYPE document_category_enum AS ENUM (
    'BUSINESS_LICENSE',
    'RENTAL_CONTRACT',
    'MANAGER_ID',
    'OTHER'
);

CREATE TYPE media_type_enum AS ENUM (
    'IMAGE',
    'VIDEO',
    'PDF'
);

CREATE TYPE media_category_enum AS ENUM (
    'BUSINESS_LICENSE_FRONT',
    'BUSINESS_LICENSE_BACK',
    'RENTAL_CONTRACT',
    'MANAGER_ID_FRONT',
    'MANAGER_ID_BACK',
    'OTHER'
);

-- ─── Brands ───────────────────────────────────────────────────────────────────
CREATE TABLE brands (
    brand_id   UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    name       VARCHAR(100) NOT NULL,
    logo_url   VARCHAR(500),
    is_active  BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ─── Cinemas ──────────────────────────────────────────────────────────────────
CREATE TABLE cinemas (
    cinema_id      UUID                 PRIMARY KEY DEFAULT gen_random_uuid(),
    brand_id       UUID                 NOT NULL REFERENCES brands(brand_id) ON DELETE RESTRICT,
    name           VARCHAR(100)         NOT NULL,
    address        TEXT                 NOT NULL,
    province_name  VARCHAR(100)         NOT NULL,
    lat            DECIMAL(10, 8)       NOT NULL,
    long           DECIMAL(11, 8)       NOT NULL,
    status         cinema_status_enum   NOT NULL DEFAULT 'PENDING',
    manager_id     UUID                 REFERENCES users(user_id) ON DELETE SET NULL,
    created_at     TIMESTAMPTZ          NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMPTZ          NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ─── Cinema Verification Documents ───────────────────────────────────────────
CREATE TABLE cinema_verification_documents (
    id                        UUID                      PRIMARY KEY DEFAULT gen_random_uuid(),
    cinema_id                 UUID                      NOT NULL REFERENCES cinemas(cinema_id) ON DELETE CASCADE,
    document_type             document_category_enum    NOT NULL,
    document_number           VARCHAR(100),
    legal_representative_name VARCHAR(100),
    issue_date                DATE,
    expiry_date               DATE,
    verification_status       verification_status_enum  NOT NULL DEFAULT 'PENDING',
    document_note             TEXT,
    verified_by               UUID                      REFERENCES users(user_id) ON DELETE SET NULL,
    verified_at               TIMESTAMPTZ,
    created_at                TIMESTAMPTZ               NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ─── Verification Media (file đính kèm cho mỗi hồ sơ) ────────────────────────
CREATE TABLE verification_media (
    id                UUID                 PRIMARY KEY DEFAULT gen_random_uuid(),
    document_id       UUID                 NOT NULL REFERENCES cinema_verification_documents(id) ON DELETE CASCADE,
    file_url          VARCHAR(500)         NOT NULL,
    file_type         media_type_enum      NOT NULL,
    document_category media_category_enum  NOT NULL DEFAULT 'OTHER',
    created_at        TIMESTAMPTZ          NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ─── Cinema Status Action Logs (audit trail) ─────────────────────────────────
CREATE TABLE cinema_status_action_logs (
    id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    entity_type     VARCHAR(50)  NOT NULL,
    entity_id       UUID         NOT NULL,
    previous_status VARCHAR(50),
    next_status     VARCHAR(50)  NOT NULL,
    action_reason   TEXT,
    action_by       UUID         REFERENCES users(user_id) ON DELETE SET NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ─── FK bổ sung cho user_role_scopes (chờ brands + cinemas tồn tại) ──────────
ALTER TABLE user_role_scopes
    ADD CONSTRAINT fk_urs_brand  FOREIGN KEY (brand_id)  REFERENCES brands(brand_id)   ON DELETE SET NULL,
    ADD CONSTRAINT fk_urs_cinema FOREIGN KEY (cinema_id) REFERENCES cinemas(cinema_id) ON DELETE SET NULL;

-- ─── Indexes ──────────────────────────────────────────────────────────────────
CREATE INDEX idx_cinemas_brand_id    ON cinemas(brand_id);
CREATE INDEX idx_cinemas_status      ON cinemas(status);
CREATE INDEX idx_cinemas_lat_long    ON cinemas(lat, long);
CREATE INDEX idx_cvd_cinema_id       ON cinema_verification_documents(cinema_id);
CREATE INDEX idx_cvd_status          ON cinema_verification_documents(verification_status);
CREATE INDEX idx_vm_document_id      ON verification_media(document_id);
CREATE INDEX idx_csal_entity         ON cinema_status_action_logs(entity_type, entity_id);
CREATE INDEX idx_urs_brand_id        ON user_role_scopes(brand_id);
CREATE INDEX idx_urs_cinema_id       ON user_role_scopes(cinema_id);
