CREATE TYPE cinema_status_enum AS ENUM ('DRAFT', 'PENDING', 'ACTIVE', 'CLOSED');
CREATE TYPE cinema_document_type_enum AS ENUM ('BRANCH_BUSINESS_CERTIFICATE', 'FIRE_SAFETY_CERTIFICATE', 'FOOD_SAFETY_LICENSE', 'PREMISES_LEASE_CONTRACT', 'CINEMA_LOCATION_LICENSE');

CREATE TABLE cinemas (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) NOT NULL,
    logo_url VARCHAR(500),
    description TEXT,
    hotline VARCHAR(20),
    address TEXT NOT NULL,
    province_name VARCHAR(100) NOT NULL,
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    lat DECIMAL(10,8) NOT NULL,
    lng DECIMAL(11,8) NOT NULL,
    status cinema_status_enum NOT NULL DEFAULT 'DRAFT',
    rejection_message TEXT,
    verify_by VARCHAR(255),
    verify_at TIMESTAMPTZ,
    submitted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    activated_by UUID REFERENCES users(id) ON DELETE SET NULL,
    brand_id UUID NOT NULL REFERENCES brands(id) ON DELETE CASCADE
);

ALTER TABLE user_role_scopes ADD CONSTRAINT fk_user_role_scopes_cinema FOREIGN KEY (cinema_id) REFERENCES cinemas(id) ON DELETE CASCADE;

CREATE TABLE cinema_documents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    document_type cinema_document_type_enum NOT NULL,
    document_number VARCHAR(100),
    legal_representative_name VARCHAR(100),
    issue_date DATE,
    expiry_date DATE,
    verification_status verification_status_enum NOT NULL DEFAULT 'PENDING',
    document_note TEXT,
    verified_at TIMESTAMPTZ,
    verified_by UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    cinema_id UUID NOT NULL REFERENCES cinemas(id) ON DELETE CASCADE,
    UNIQUE (cinema_id, document_type)
);

ALTER TABLE verification_media ADD COLUMN cinema_document_id UUID REFERENCES cinema_documents(id) ON DELETE CASCADE;
