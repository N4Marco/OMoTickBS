-- ============================================================================
-- V1: FULL INIT SCHEMA — OMoTickBS
-- Nguồn: database-design.md (source of truth)
-- ============================================================================

CREATE EXTENSION IF NOT EXISTS btree_gist;

-- ==============================================================================
-- ENUMS
-- ==============================================================================
CREATE TYPE permission_action_enum AS ENUM ('CREATE', 'READ', 'UPDATE', 'DELETE', 'APPROVE', 'REJECT');
CREATE TYPE brand_status_enum AS ENUM ('DRAFT', 'PENDING', 'ACTIVE');
CREATE TYPE cinema_status_enum AS ENUM ('DRAFT', 'PENDING', 'ACTIVE', 'CLOSED');
CREATE TYPE verification_status_enum AS ENUM ('PENDING', 'VERIFIED', 'REJECTED');
CREATE TYPE brand_document_type_enum AS ENUM (
    'BUSINESS_REGISTRATION_CERTIFICATE',
    'FILM_SCREENING_LICENSE',
    'TRADEMARK_CERTIFICATE'
);
CREATE TYPE cinema_document_type_enum AS ENUM (
    'BRANCH_BUSINESS_CERTIFICATE',
    'FIRE_SAFETY_CERTIFICATE',
    'FOOD_SAFETY_LICENSE',
    'PREMISES_LEASE_CONTRACT',
    'CINEMA_LOCATION_LICENSE'
);
CREATE TYPE media_type_enum AS ENUM ('IMAGE', 'PDF');
CREATE TYPE entity_type AS ENUM ('BRAND', 'CINEMA', 'BOOKING', 'PROMOTION', 'CONFIG');
CREATE TYPE age_rating_enum AS ENUM ('G', 'PG', 'PG_13', 'R', 'NC_17');
CREATE TYPE movie_status_enum AS ENUM ('DRAFT', 'PUBLISHED', 'UNPUBLISHED');
CREATE TYPE cinema_movie_assignment_status_enum AS ENUM ('ASSIGNED', 'COMPLETED', 'REVOKED');
CREATE TYPE seat_status_base_enum AS ENUM ('ACTIVE', 'INACTIVE', 'MAINTENANCE');
CREATE TYPE screening_status_enum AS ENUM ('SCHEDULED', 'ONGOING', 'COMPLETED', 'CANCELLED');
CREATE TYPE screening_seat_status_enum AS ENUM ('AVAILABLE', 'HELD', 'BOOKED', 'BLOCKED');
CREATE TYPE booking_status_enum AS ENUM (
    'PENDING_PAYMENT', 'CONFIRMED', 'PAYMENT_FAILED', 'EXPIRED', 'CANCELLED', 'CHECKED_IN'
);
CREATE TYPE payment_gateway_enum AS ENUM ('VNPAY', 'MOMO', 'ZALOPAY');
CREATE TYPE payment_status_enum AS ENUM ('INITIATED', 'COMPLETED', 'FAILED', 'REFUNDED');
CREATE TYPE loyalty_tx_type_enum AS ENUM ('CREDIT', 'DEBIT');
CREATE TYPE loyalty_tx_reason_enum AS ENUM (
    'BOOKING_REWARD', 'VOUCHER_REDEEM', 'ADMIN_ADJUSTMENT', 'EXPIRY'
);
CREATE TYPE voucher_type_enum AS ENUM ('LOYALTY_REDEEM', 'EVENT_DISCOUNT', 'ADMIN_ISSUED');
CREATE TYPE voucher_status_enum AS ENUM ('ACTIVE', 'LOCKED', 'USED', 'EXPIRED');
CREATE TYPE event_discount_type_enum AS ENUM ('PERCENTAGE', 'FIXED_AMOUNT');
CREATE TYPE event_status_enum AS ENUM ('PENDING', 'APPROVED', 'REJECTED', 'EXPIRED', 'DISABLED');

-- ==============================================================================
-- 1. RBAC
-- ==============================================================================
CREATE TABLE roles (
    role_id     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    role_name   VARCHAR(50) UNIQUE NOT NULL,
    description TEXT
);
CREATE TABLE permissions (
    permission_id     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    permission_action permission_action_enum NOT NULL,
    UNIQUE(permission_action)
);
CREATE TABLE role_permissions (
    role_permissions_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    role_id             UUID NOT NULL REFERENCES roles(role_id) ON DELETE CASCADE,
    permission_id       UUID NOT NULL REFERENCES permissions(permission_id) ON DELETE CASCADE,
    UNIQUE(role_id, permission_id)
);

-- ==============================================================================
-- 2. USERS
-- (email VARCHAR(255) — 50 quá nhỏ cho RFC 5321; avatar_url + updated_at giữ lại theo entity)
-- ==============================================================================
CREATE TABLE users (
    user_id       UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    email         VARCHAR(255) UNIQUE NOT NULL,
    phone         VARCHAR(11)  UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name     VARCHAR(100) NOT NULL,
    avatar_url    VARCHAR(500),
    is_active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ==============================================================================
-- 3. BRANDS & CINEMAS
-- ==============================================================================
CREATE TABLE brands (
    brand_id     UUID              PRIMARY KEY DEFAULT gen_random_uuid(),
    name         VARCHAR(100)      UNIQUE NOT NULL,
    logo_url     VARCHAR(255),
    description  TEXT,
    owner_id     UUID              REFERENCES users(user_id) ON DELETE SET NULL,
    status       brand_status_enum DEFAULT 'DRAFT',
    submitted_at TIMESTAMPTZ,
    created_at   TIMESTAMPTZ       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMPTZ       NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE cinemas (
    cinema_id     UUID               PRIMARY KEY DEFAULT gen_random_uuid(),
    brand_id      UUID               NOT NULL REFERENCES brands(brand_id) ON DELETE RESTRICT,
    name          VARCHAR(100)       NOT NULL,
    address       TEXT               NOT NULL,
    province_name VARCHAR(100)       NOT NULL,
    lat           DECIMAL(10, 8)     NOT NULL,
    long          DECIMAL(11, 8)     NOT NULL,
    hotline       VARCHAR(20),
    status        cinema_status_enum DEFAULT 'DRAFT',
    is_primary    BOOLEAN            DEFAULT FALSE,
    manager_id    UUID               REFERENCES users(user_id) ON DELETE SET NULL,
    submitted_at  TIMESTAMPTZ,
    created_at    TIMESTAMPTZ        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMPTZ        NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ==============================================================================
-- 4. USER-ROLE-SCOPE
-- ==============================================================================
CREATE TABLE user_role_scopes (
    user_role_scopes_id UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             UUID        NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    role_id             UUID        NOT NULL REFERENCES roles(role_id) ON DELETE CASCADE,
    brand_id            UUID        REFERENCES brands(brand_id) ON DELETE SET NULL,
    cinema_id           UUID        REFERENCES cinemas(cinema_id) ON DELETE SET NULL,
    assigned_at         TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE NULLS NOT DISTINCT (user_id, role_id, brand_id, cinema_id)
);

-- ==============================================================================
-- 5. BRAND/CINEMA DOCUMENTS & MEDIA
-- ==============================================================================
CREATE TABLE brand_documents (
    id                        UUID                       PRIMARY KEY DEFAULT gen_random_uuid(),
    brand_id                  UUID                       NOT NULL REFERENCES brands(brand_id) ON DELETE CASCADE,
    document_type             brand_document_type_enum   NOT NULL,
    document_number           VARCHAR(100),
    legal_representative_name VARCHAR(100),
    issue_date                DATE,
    expiry_date               DATE,
    verification_status       verification_status_enum   DEFAULT 'PENDING',
    document_note             TEXT,
    verified_by               UUID                       REFERENCES users(user_id) ON DELETE SET NULL,
    verified_at               TIMESTAMPTZ,
    created_at                TIMESTAMPTZ                NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (brand_id, document_type)
);

CREATE TABLE cinema_documents (
    id                        UUID                        PRIMARY KEY DEFAULT gen_random_uuid(),
    cinema_id                 UUID                        NOT NULL REFERENCES cinemas(cinema_id) ON DELETE CASCADE,
    document_type             cinema_document_type_enum   NOT NULL,
    document_number           VARCHAR(100),
    legal_representative_name VARCHAR(100),
    issue_date                DATE,
    expiry_date               DATE,
    verification_status       verification_status_enum    DEFAULT 'PENDING',
    conditions_note           TEXT,
    document_note             TEXT,
    verified_by               UUID                        REFERENCES users(user_id) ON DELETE SET NULL,
    verified_at               TIMESTAMPTZ,
    submission_version        INT                         NOT NULL DEFAULT 1,
    created_at                TIMESTAMPTZ                 NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (cinema_id, document_type)
);

CREATE TABLE verification_media (
    id                 UUID             PRIMARY KEY DEFAULT gen_random_uuid(),
    brand_document_id  UUID             REFERENCES brand_documents(id) ON DELETE CASCADE,
    cinema_document_id UUID             REFERENCES cinema_documents(id) ON DELETE CASCADE,
    file_url           VARCHAR(255)     NOT NULL,
    file_type          media_type_enum  NOT NULL,
    CONSTRAINT exactly_one_parent CHECK (
        (brand_document_id IS NOT NULL)::int + (cinema_document_id IS NOT NULL)::int = 1
    )
);

-- ==============================================================================
-- 6. AUDIT TRAIL
-- ==============================================================================
CREATE TABLE status_action_logs (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    entity_type     entity_type NOT NULL,
    entity_id       UUID        NOT NULL,
    previous_status VARCHAR(50),
    next_status     VARCHAR(50) NOT NULL,
    action_description TEXT,
    action_by       UUID        REFERENCES users(user_id) ON DELETE SET NULL,
    cinema_id       UUID        REFERENCES cinemas(cinema_id) ON DELETE SET NULL,
    extra_data      JSONB,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ==============================================================================
-- 7. MOVIES & CATALOG
-- ==============================================================================
CREATE TABLE movies (
    movie_id          UUID             PRIMARY KEY DEFAULT gen_random_uuid(),
    title             VARCHAR(255)     NOT NULL,
    original_title    VARCHAR(255),
    description       TEXT,
    duration_minutes  INT              NOT NULL CHECK (duration_minutes > 0),
    age_rating        age_rating_enum  NOT NULL DEFAULT 'PG',
    language          VARCHAR(50),
    subtitle_language VARCHAR(50),
    release_date      DATE,
    poster_url        VARCHAR(500),
    trailer_url       VARCHAR(500),
    status            movie_status_enum DEFAULT 'DRAFT',
    created_by        UUID             REFERENCES users(user_id) ON DELETE SET NULL,
    created_at        TIMESTAMPTZ      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMPTZ      NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE genres (
    genre_id UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    name     VARCHAR(100) UNIQUE NOT NULL
);

CREATE TABLE movie_genres (
    movie_id UUID NOT NULL REFERENCES movies(movie_id) ON DELETE CASCADE,
    genre_id UUID NOT NULL REFERENCES genres(genre_id) ON DELETE CASCADE,
    PRIMARY KEY (movie_id, genre_id)
);

CREATE TABLE brand_movies (
    brand_movie_id UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    brand_id       UUID        NOT NULL REFERENCES brands(brand_id) ON DELETE CASCADE,
    movie_id       UUID        NOT NULL REFERENCES movies(movie_id) ON DELETE CASCADE,
    pulled_by      UUID        REFERENCES users(user_id) ON DELETE SET NULL,
    pulled_at      TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (brand_id, movie_id)
);

CREATE TABLE cinema_movies (
    cinema_movie_id   UUID                                  PRIMARY KEY DEFAULT gen_random_uuid(),
    cinema_id         UUID                                  NOT NULL REFERENCES cinemas(cinema_id) ON DELETE CASCADE,
    movie_id          UUID                                  NOT NULL REFERENCES movies(movie_id) ON DELETE CASCADE,
    assigned_by       UUID                                  REFERENCES users(user_id) ON DELETE SET NULL,
    assigned_at       TIMESTAMPTZ                           DEFAULT CURRENT_TIMESTAMP,
    start_date        DATE,
    end_date          DATE,
    min_showtimes_per_day INT                               DEFAULT 0,
    assignment_status cinema_movie_assignment_status_enum   DEFAULT 'ASSIGNED',
    note              TEXT,
    UNIQUE (cinema_id, movie_id)
);

-- ==============================================================================
-- 8. ROOMS & SEATS
-- ==============================================================================
CREATE TABLE rooms (
    room_id    UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    cinema_id  UUID         NOT NULL REFERENCES cinemas(cinema_id) ON DELETE CASCADE,
    name       VARCHAR(100) NOT NULL,
    total_rows INT          NOT NULL CHECK (total_rows > 0),
    total_cols INT          NOT NULL CHECK (total_cols > 0),
    is_active  BOOLEAN      DEFAULT TRUE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (cinema_id, name)
);

CREATE TABLE seat_types (
    seat_type_id UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    cinema_id    UUID         NOT NULL REFERENCES cinemas(cinema_id) ON DELETE CASCADE,
    name         VARCHAR(100) NOT NULL,
    color_hex    VARCHAR(7)   DEFAULT '#4CAF50',
    base_price   BIGINT       NOT NULL CHECK (base_price >= 0),
    description  TEXT,
    UNIQUE (cinema_id, name)
);

CREATE TABLE seats (
    seat_id            UUID                   PRIMARY KEY DEFAULT gen_random_uuid(),
    room_id            UUID                   NOT NULL REFERENCES rooms(room_id) ON DELETE CASCADE,
    seat_type_id       UUID                   NOT NULL REFERENCES seat_types(seat_type_id) ON DELETE RESTRICT,
    row_label          VARCHAR(5)             NOT NULL,
    col_number         INT                    NOT NULL CHECK (col_number > 0),
    seat_label         VARCHAR(10)            GENERATED ALWAYS AS (row_label || col_number::TEXT) STORED,
    status             seat_status_base_enum  DEFAULT 'ACTIVE',
    is_couple_seat     BOOLEAN                DEFAULT FALSE,
    couple_pair_seat_id UUID                  REFERENCES seats(seat_id),
    UNIQUE (room_id, row_label, col_number)
);

-- ==============================================================================
-- 9. SCREENINGS
-- ==============================================================================
CREATE TABLE screenings (
    screening_id        UUID                  PRIMARY KEY DEFAULT gen_random_uuid(),
    cinema_id           UUID                  NOT NULL REFERENCES cinemas(cinema_id) ON DELETE CASCADE,
    room_id             UUID                  NOT NULL REFERENCES rooms(room_id) ON DELETE RESTRICT,
    movie_id            UUID                  NOT NULL REFERENCES movies(movie_id) ON DELETE RESTRICT,
    start_time          TIMESTAMPTZ           NOT NULL,
    end_time            TIMESTAMPTZ           NOT NULL,
    status              screening_status_enum DEFAULT 'SCHEDULED',
    base_price_override BIGINT,
    created_by          UUID                  REFERENCES users(user_id) ON DELETE SET NULL,
    created_at          TIMESTAMPTZ           NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT no_room_overlap EXCLUDE USING gist (
        room_id WITH =,
        tstzrange(start_time, end_time) WITH &&
    )
);

CREATE TABLE screening_seat_status (
    id           UUID                        PRIMARY KEY DEFAULT gen_random_uuid(),
    screening_id UUID                        NOT NULL REFERENCES screenings(screening_id) ON DELETE CASCADE,
    seat_id      UUID                        NOT NULL REFERENCES seats(seat_id) ON DELETE CASCADE,
    status       screening_seat_status_enum  DEFAULT 'AVAILABLE',
    UNIQUE (screening_id, seat_id)
);

-- ==============================================================================
-- 10. BOOKINGS
-- ==============================================================================
CREATE TABLE bookings (
    booking_id     UUID                  PRIMARY KEY DEFAULT gen_random_uuid(),
    screening_id   UUID                  NOT NULL REFERENCES screenings(screening_id) ON DELETE RESTRICT,
    user_id        UUID                  REFERENCES users(user_id) ON DELETE SET NULL,
    guest_name     VARCHAR(100),
    guest_email    VARCHAR(100),
    guest_phone    VARCHAR(15),
    status         booking_status_enum   DEFAULT 'PENDING_PAYMENT',
    subtotal       BIGINT                NOT NULL,
    discount_amount BIGINT               DEFAULT 0,
    final_amount   BIGINT                NOT NULL,
    voucher_id     UUID,
    expires_at     TIMESTAMPTZ           NOT NULL,
    confirmed_at   TIMESTAMPTZ,
    checked_in_by  UUID                  REFERENCES users(user_id) ON DELETE SET NULL,
    checked_in_at  TIMESTAMPTZ,
    created_at     TIMESTAMPTZ           NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT guest_or_member CHECK (
        (user_id IS NOT NULL) OR (guest_email IS NOT NULL AND guest_phone IS NOT NULL)
    )
);

CREATE TABLE booking_items (
    booking_item_id    UUID   PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_id         UUID   NOT NULL REFERENCES bookings(booking_id) ON DELETE CASCADE,
    seat_id            UUID   NOT NULL REFERENCES seats(seat_id) ON DELETE RESTRICT,
    seat_type_snapshot VARCHAR(100) NOT NULL,
    price_snapshot     BIGINT NOT NULL,
    UNIQUE (booking_id, seat_id)
);

-- ==============================================================================
-- 11. AUDIT ALERT LOGS (sau bookings vì có FK → bookings)
-- ==============================================================================
CREATE TABLE audit_alert_logs (
    id                     UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    alert_type             VARCHAR(100) NOT NULL,
    booking_id             UUID        REFERENCES bookings(booking_id) ON DELETE SET NULL,
    gateway_transaction_id VARCHAR(255),
    description            TEXT,
    resolved               BOOLEAN     DEFAULT FALSE,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ==============================================================================
-- 12. PAYMENTS
-- ==============================================================================
CREATE TABLE payment_transactions (
    transaction_id         UUID                   PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_id             UUID                   NOT NULL REFERENCES bookings(booking_id) ON DELETE RESTRICT,
    gateway                payment_gateway_enum   NOT NULL,
    gateway_transaction_id VARCHAR(255)           UNIQUE,
    idempotency_key        VARCHAR(255)           UNIQUE NOT NULL,
    amount                 BIGINT                 NOT NULL,
    currency               VARCHAR(10)            DEFAULT 'VND',
    status                 payment_status_enum    DEFAULT 'INITIATED',
    initiated_at           TIMESTAMPTZ            NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at           TIMESTAMPTZ
);

CREATE TABLE payment_events (
    id                     UUID                  PRIMARY KEY DEFAULT gen_random_uuid(),
    transaction_id         UUID                  REFERENCES payment_transactions(transaction_id) ON DELETE SET NULL,
    gateway                payment_gateway_enum  NOT NULL,
    gateway_transaction_id VARCHAR(255),
    event_type             VARCHAR(50)           NOT NULL,
    raw_payload            JSONB                 NOT NULL,
    signature_valid        BOOLEAN               NOT NULL,
    processed_at           TIMESTAMPTZ           NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ==============================================================================
-- 13. LOYALTY & VOUCHERS
-- ==============================================================================
CREATE TABLE loyalty_accounts (
    account_id      UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID        UNIQUE NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    points          INT         DEFAULT 0 CHECK (points >= 0),
    lifetime_points INT         DEFAULT 0,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE loyalty_transactions (
    tx_id         UUID                    PRIMARY KEY DEFAULT gen_random_uuid(),
    account_id    UUID                    NOT NULL REFERENCES loyalty_accounts(account_id) ON DELETE CASCADE,
    type          loyalty_tx_type_enum    NOT NULL,
    amount        INT                     NOT NULL CHECK (amount > 0),
    balance_after INT                     NOT NULL,
    reason        loyalty_tx_reason_enum  NOT NULL,
    booking_id    UUID                    REFERENCES bookings(booking_id) ON DELETE SET NULL,
    description   TEXT,
    created_at    TIMESTAMPTZ             NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE vouchers (
    voucher_id       UUID                  PRIMARY KEY DEFAULT gen_random_uuid(),
    code             VARCHAR(20)           UNIQUE NOT NULL,
    type             voucher_type_enum     NOT NULL,
    user_id          UUID                  REFERENCES users(user_id) ON DELETE CASCADE,
    discount_amount  BIGINT,
    discount_percent DECIMAL(5, 2),
    min_order_amount BIGINT                DEFAULT 0,
    max_discount_cap BIGINT,
    status           voucher_status_enum   DEFAULT 'ACTIVE',
    valid_from       TIMESTAMPTZ           NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at       TIMESTAMPTZ           NOT NULL,
    used_at          TIMESTAMPTZ,
    booking_id       UUID                  REFERENCES bookings(booking_id) ON DELETE SET NULL,
    created_at       TIMESTAMPTZ           NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT discount_type_check CHECK (
        (discount_amount IS NOT NULL AND discount_percent IS NULL) OR
        (discount_amount IS NULL AND discount_percent IS NOT NULL)
    )
);

-- FK voucher → bookings (voucher tạo trước bookings dùng; FK thêm sau)
ALTER TABLE bookings
    ADD CONSTRAINT fk_booking_voucher FOREIGN KEY (voucher_id) REFERENCES vouchers(voucher_id) ON DELETE SET NULL;

-- ==============================================================================
-- 14. EVENTS / PROMOTIONS
-- ==============================================================================
CREATE TABLE cinema_events (
    event_id                UUID                     PRIMARY KEY DEFAULT gen_random_uuid(),
    brand_id                UUID                     REFERENCES brands(brand_id) ON DELETE CASCADE,
    cinema_id               UUID                     REFERENCES cinemas(cinema_id) ON DELETE CASCADE,
    CONSTRAINT has_scope CHECK (brand_id IS NOT NULL OR cinema_id IS NOT NULL),
    name                    VARCHAR(255)             NOT NULL,
    description             TEXT,
    proposal_reason         TEXT,
    discount_type           event_discount_type_enum NOT NULL,
    discount_value          BIGINT                   NOT NULL CHECK (discount_value > 0),
    max_discount_cap        BIGINT,
    applies_to_seat_type_id UUID                     REFERENCES seat_types(seat_type_id) ON DELETE SET NULL,
    valid_from              TIMESTAMPTZ              NOT NULL,
    valid_until             TIMESTAMPTZ              NOT NULL,
    status                  event_status_enum        DEFAULT 'PENDING',
    review_reason           TEXT,
    reviewed_by             UUID                     REFERENCES users(user_id) ON DELETE SET NULL,
    reviewed_at             TIMESTAMPTZ,
    created_by              UUID                     REFERENCES users(user_id) ON DELETE SET NULL,
    created_at              TIMESTAMPTZ              NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT valid_date_range CHECK (valid_until > valid_from)
);

-- ==============================================================================
-- 15. BRAND CONFIG
-- ==============================================================================
CREATE TABLE brand_configs (
    config_id                           UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    brand_id                            UUID        NOT NULL UNIQUE REFERENCES brands(brand_id) ON DELETE CASCADE,
    seat_hold_ttl_seconds               INT         NOT NULL DEFAULT 900,
    max_seats_per_order                 INT         NOT NULL DEFAULT 8,
    block_single_seat_at_edge           BOOLEAN     NOT NULL DEFAULT TRUE,
    block_single_seat_in_middle         BOOLEAN     NOT NULL DEFAULT TRUE,
    ignore_block_when_occupancy_less_than INT        NOT NULL DEFAULT 20,
    ignore_rule_before_showtime_minutes INT         NOT NULL DEFAULT 30,
    seat_type_row_exempt                JSONB       NOT NULL DEFAULT '[]',
    cleaning_buffer_time_minutes        INT         NOT NULL DEFAULT 15,
    allow_cinema_promotion              BOOLEAN     NOT NULL DEFAULT FALSE,
    auto_approve_promotion              BOOLEAN     NOT NULL DEFAULT FALSE,
    allow_manager_create_staff          BOOLEAN     NOT NULL DEFAULT FALSE,
    effective_from                      DATE,
    updated_by                          UUID        REFERENCES users(user_id) ON DELETE SET NULL,
    updated_at                          TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ==============================================================================
-- INDEXES
-- ==============================================================================
-- RBAC & Users
CREATE INDEX idx_user_role_scopes_user   ON user_role_scopes(user_id);
CREATE INDEX idx_user_role_scopes_cinema ON user_role_scopes(cinema_id);
CREATE INDEX idx_user_role_scopes_brand  ON user_role_scopes(brand_id);

-- Brands & Cinemas
CREATE INDEX idx_brands_status           ON brands(status);
CREATE INDEX idx_brands_owner_id         ON brands(owner_id);
CREATE INDEX idx_cinemas_lat_long        ON cinemas(lat, long);
CREATE INDEX idx_cinemas_brand_status    ON cinemas(brand_id, status);
CREATE INDEX idx_cinemas_is_primary      ON cinemas(brand_id, is_primary) WHERE is_primary = TRUE;
CREATE UNIQUE INDEX uq_cinemas_one_primary_per_brand ON cinemas(brand_id) WHERE is_primary = TRUE;

-- Documents & Media
CREATE INDEX idx_brand_documents_brand   ON brand_documents(brand_id);
CREATE INDEX idx_cinema_documents_cinema ON cinema_documents(cinema_id);
CREATE INDEX idx_cinema_documents_version ON cinema_documents(cinema_id, submission_version DESC);
CREATE INDEX idx_vm_brand_document       ON verification_media(brand_document_id);
CREATE INDEX idx_vm_cinema_document      ON verification_media(cinema_document_id);

-- Audit
CREATE INDEX idx_status_logs_entity      ON status_action_logs(entity_type, entity_id);
CREATE INDEX idx_audit_alerts_booking    ON audit_alert_logs(booking_id);
CREATE INDEX idx_audit_alerts_unresolved ON audit_alert_logs(resolved) WHERE resolved = FALSE;
CREATE INDEX idx_audit_alerts_type       ON audit_alert_logs(alert_type, resolved);

-- Movies
CREATE INDEX idx_movies_status           ON movies(status);
CREATE INDEX idx_movies_release_date     ON movies(release_date);
CREATE INDEX idx_brand_movies_brand      ON brand_movies(brand_id);
CREATE INDEX idx_cinema_movies_cinema    ON cinema_movies(cinema_id);

-- Screenings
CREATE INDEX idx_screenings_cinema_start         ON screenings(cinema_id, start_time);
CREATE INDEX idx_screenings_movie                ON screenings(movie_id);
CREATE INDEX idx_screening_seat_status_screening ON screening_seat_status(screening_id);
CREATE INDEX idx_screening_seat_status_status    ON screening_seat_status(status);

-- Bookings
CREATE INDEX idx_bookings_user       ON bookings(user_id);
CREATE INDEX idx_bookings_guest_email ON bookings(guest_email);
CREATE INDEX idx_bookings_screening  ON bookings(screening_id);
CREATE INDEX idx_bookings_status     ON bookings(status);
CREATE INDEX idx_bookings_expires_at ON bookings(expires_at) WHERE status = 'PENDING_PAYMENT';
CREATE INDEX idx_bookings_checked_in ON bookings(checked_in_at) WHERE status = 'CHECKED_IN';

-- Payments
CREATE INDEX idx_payment_transactions_booking ON payment_transactions(booking_id);
CREATE INDEX idx_payment_events_gateway_txn   ON payment_events(gateway_transaction_id);

-- Loyalty
CREATE INDEX idx_loyalty_transactions_account ON loyalty_transactions(account_id);
CREATE INDEX idx_vouchers_user_status          ON vouchers(user_id, status);
CREATE INDEX idx_vouchers_code                 ON vouchers(code);

-- Events
CREATE INDEX idx_cinema_events_cinema_status ON cinema_events(cinema_id, status, valid_from, valid_until);
CREATE INDEX idx_cinema_events_brand_status  ON cinema_events(brand_id, status, valid_from, valid_until);

-- Brand configs
CREATE INDEX idx_brand_configs_brand ON brand_configs(brand_id);

-- ==============================================================================
-- SEED DATA
-- ==============================================================================
INSERT INTO roles (role_id, role_name, description) VALUES
    ('00000000-0000-0000-0000-000000000001', 'SUPER_ADMIN',    N'Quản trị nền tảng'),
    ('00000000-0000-0000-0000-000000000002', 'BRAND_ADMIN',    N'Quản trị chuỗi rạp'),
    ('00000000-0000-0000-0000-000000000003', 'CINEMA_MANAGER', N'Quản lý rạp chi nhánh'),
    ('00000000-0000-0000-0000-000000000004', 'MEMBER',         N'Thành viên đã đăng ký'),
    ('00000000-0000-0000-0000-000000000005', 'TICKET_STAFF',   N'Nhân viên soát vé tại rạp');

INSERT INTO permissions (permission_id, permission_action) VALUES
    ('10000000-0000-0000-0000-000000000001', 'CREATE'),
    ('10000000-0000-0000-0000-000000000002', 'READ'),
    ('10000000-0000-0000-0000-000000000003', 'UPDATE'),
    ('10000000-0000-0000-0000-000000000004', 'DELETE'),
    ('10000000-0000-0000-0000-000000000005', 'APPROVE'),
    ('10000000-0000-0000-0000-000000000006', 'REJECT');

INSERT INTO role_permissions (role_id, permission_id) VALUES
    -- SUPER_ADMIN: ALL
    ('00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000001'),
    ('00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000002'),
    ('00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003'),
    ('00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000004'),
    ('00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000005'),
    ('00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000006'),
    -- BRAND_ADMIN: CREATE, READ, UPDATE, DELETE
    ('00000000-0000-0000-0000-000000000002', '10000000-0000-0000-0000-000000000001'),
    ('00000000-0000-0000-0000-000000000002', '10000000-0000-0000-0000-000000000002'),
    ('00000000-0000-0000-0000-000000000002', '10000000-0000-0000-0000-000000000003'),
    ('00000000-0000-0000-0000-000000000002', '10000000-0000-0000-0000-000000000004'),
    -- CINEMA_MANAGER: CREATE, READ, UPDATE
    ('00000000-0000-0000-0000-000000000003', '10000000-0000-0000-0000-000000000001'),
    ('00000000-0000-0000-0000-000000000003', '10000000-0000-0000-0000-000000000002'),
    ('00000000-0000-0000-0000-000000000003', '10000000-0000-0000-0000-000000000003'),
    -- MEMBER: READ only
    ('00000000-0000-0000-0000-000000000004', '10000000-0000-0000-0000-000000000002'),
    -- TICKET_STAFF: READ only
    ('00000000-0000-0000-0000-000000000005', '10000000-0000-0000-0000-000000000002');
