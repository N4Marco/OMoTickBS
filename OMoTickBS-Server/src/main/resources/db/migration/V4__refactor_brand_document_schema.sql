-- ==============================================================================
-- V4: Tái cấu trúc schema xác minh tổ chức
--
-- Thay đổi từ V3:
--   1. Thêm brand_status_enum, brand_document_type_enum, cinema_document_type_enum
--   2. Bổ sung cột brands: description, owner_id, status (thay is_active)
--   3. Bổ sung cột cinemas: is_primary
--   4. Thay thế cinema_verification_documents bằng brand_documents + cinema_documents
--   5. Xây dựng lại verification_media (dual FK thay vì single FK)
--   6. Đổi tên cinema_status_action_logs → status_action_logs
--   7. Xoá enums cũ: document_category_enum, media_category_enum
-- ==============================================================================

-- ─── 1. Enums mới ─────────────────────────────────────────────────────────────
CREATE TYPE brand_status_enum AS ENUM (
    'DRAFT',
    'PENDING',
    'ACTIVE'
);

-- 3 loại tài liệu bắt buộc khi đăng ký Brand
CREATE TYPE brand_document_type_enum AS ENUM (
    'BUSINESS_REGISTRATION_CERTIFICATE',  -- GCNĐKDN
    'FILM_SCREENING_LICENSE',             -- Giấy phép chiếu phim (công ty)
    'TRADEMARK_CERTIFICATE'               -- Giấy chứng nhận nhãn hiệu SHTT
);

-- 5 loại tài liệu mỗi lần mở rạp (FOOD_SAFETY_LICENSE và CINEMA_LOCATION_LICENSE tuỳ chọn)
CREATE TYPE cinema_document_type_enum AS ENUM (
    'BRANCH_BUSINESS_CERTIFICATE',  -- Giấy CN chi nhánh / địa điểm kinh doanh
    'FIRE_SAFETY_CERTIFICATE',      -- Giấy CN PCCC (địa điểm)
    'FOOD_SAFETY_LICENSE',          -- Giấy phép ATTP (nếu có F&B)
    'PREMISES_LEASE_CONTRACT',      -- Hợp đồng thuê mặt bằng
    'CINEMA_LOCATION_LICENSE'       -- Giấy phép địa điểm chiếu phim (nếu yêu cầu)
);

-- ─── 2. Xoá bảng cũ (theo thứ tự phụ thuộc) ──────────────────────────────────

-- verification_media cũ phụ thuộc vào cinema_verification_documents
DROP TABLE IF EXISTS verification_media;

DROP TABLE IF EXISTS cinema_verification_documents;

DROP TABLE IF EXISTS cinema_status_action_logs;

-- ─── 3. Xoá enums cũ ─────────────────────────────────────────────────────────
DROP TYPE IF EXISTS document_category_enum;
DROP TYPE IF EXISTS media_category_enum;

-- ─── 4. Cập nhật bảng brands ──────────────────────────────────────────────────
ALTER TABLE brands
    ADD COLUMN description TEXT,
    ADD COLUMN owner_id    UUID REFERENCES users(user_id) ON DELETE SET NULL,
    ADD COLUMN status      brand_status_enum NOT NULL DEFAULT 'DRAFT';

-- Chuyển giá trị is_active → status trước khi xoá cột
UPDATE brands SET status = CASE WHEN is_active = TRUE THEN 'ACTIVE'::brand_status_enum ELSE 'DRAFT'::brand_status_enum END;

ALTER TABLE brands DROP COLUMN is_active;

-- ─── 5. Cập nhật bảng cinemas ─────────────────────────────────────────────────
ALTER TABLE cinemas
    ADD COLUMN is_primary BOOLEAN NOT NULL DEFAULT FALSE;

-- ─── 6. Tạo bảng brand_documents ─────────────────────────────────────────────
CREATE TABLE brand_documents (
    id                        UUID                       PRIMARY KEY DEFAULT gen_random_uuid(),
    brand_id                  UUID                       NOT NULL REFERENCES brands(brand_id) ON DELETE CASCADE,
    document_type             brand_document_type_enum   NOT NULL,
    document_number           VARCHAR(100),
    legal_representative_name VARCHAR(100),
    issue_date                DATE,
    expiry_date               DATE,
    verification_status       verification_status_enum   NOT NULL DEFAULT 'PENDING',
    document_note             TEXT,
    verified_by               UUID                       REFERENCES users(user_id) ON DELETE SET NULL,
    verified_at               TIMESTAMPTZ,
    created_at                TIMESTAMPTZ                NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (brand_id, document_type)
);

-- ─── 7. Tạo bảng cinema_documents ────────────────────────────────────────────
-- document_number NULL = tài liệu tuỳ chọn không áp dụng
CREATE TABLE cinema_documents (
    id                        UUID                        PRIMARY KEY DEFAULT gen_random_uuid(),
    cinema_id                 UUID                        NOT NULL REFERENCES cinemas(cinema_id) ON DELETE CASCADE,
    document_type             cinema_document_type_enum   NOT NULL,
    document_number           VARCHAR(100),
    legal_representative_name VARCHAR(100),
    issue_date                DATE,
    expiry_date               DATE,
    verification_status       verification_status_enum    NOT NULL DEFAULT 'PENDING',
    document_note             TEXT,
    verified_by               UUID                        REFERENCES users(user_id) ON DELETE SET NULL,
    verified_at               TIMESTAMPTZ,
    created_at                TIMESTAMPTZ                 NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (cinema_id, document_type)
);

-- ─── 8. Tạo lại verification_media (dual FK) ─────────────────────────────────
CREATE TABLE verification_media (
    id                 UUID             PRIMARY KEY DEFAULT gen_random_uuid(),
    brand_document_id  UUID             REFERENCES brand_documents(id) ON DELETE CASCADE,
    cinema_document_id UUID             REFERENCES cinema_documents(id) ON DELETE CASCADE,
    file_url           VARCHAR(500)     NOT NULL,
    file_type          media_type_enum  NOT NULL,
    created_at         TIMESTAMPTZ      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT exactly_one_parent CHECK (
        (brand_document_id IS NOT NULL)::int + (cinema_document_id IS NOT NULL)::int = 1
    )
);

-- ─── 9. Tạo bảng status_action_logs (đổi tên từ cinema_status_action_logs) ───
CREATE TABLE status_action_logs (
    id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    entity_type     VARCHAR(50)  NOT NULL,
    entity_id       UUID         NOT NULL,
    previous_status VARCHAR(50),
    next_status     VARCHAR(50)  NOT NULL,
    action_reason   TEXT,
    action_by       UUID         REFERENCES users(user_id) ON DELETE SET NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ─── 10. Indexes ──────────────────────────────────────────────────────────────
CREATE INDEX idx_brands_status              ON brands(status);
CREATE INDEX idx_brands_owner_id            ON brands(owner_id);
CREATE INDEX idx_brand_documents_brand_id   ON brand_documents(brand_id);
CREATE INDEX idx_brand_documents_status     ON brand_documents(verification_status);
CREATE INDEX idx_cinema_documents_cinema_id ON cinema_documents(cinema_id);
CREATE INDEX idx_cinema_documents_status    ON cinema_documents(verification_status);
CREATE INDEX idx_vm_brand_document          ON verification_media(brand_document_id);
CREATE INDEX idx_vm_cinema_document         ON verification_media(cinema_document_id);
CREATE INDEX idx_status_logs_entity         ON status_action_logs(entity_type, entity_id);
