CREATE TYPE brand_status_enum AS ENUM ('DRAFT', 'PENDING', 'ACTIVE');
CREATE TYPE brand_document_type_enum AS ENUM ('BUSINESS_REGISTRATION_CERTIFICATE', 'FILM_SCREENING_LICENSE', 'TRADEMARK_CERTIFICATE');
CREATE TYPE verification_status_enum AS ENUM ('DRAFT', 'PENDING', 'VERIFIED');
CREATE TYPE media_type_enum AS ENUM ('IMAGE', 'PDF');
CREATE TYPE entity_type_enum AS ENUM ('BRAND', 'CINEMA');

CREATE TABLE brands (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) UNIQUE NOT NULL,
    logo_url VARCHAR(500),
    description TEXT,
    hotline VARCHAR(20),
    status brand_status_enum NOT NULL DEFAULT 'DRAFT',
    rejection_message TEXT,
    submitted_at TIMESTAMPTZ,
    activated_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    activated_by UUID REFERENCES users(id) ON DELETE SET NULL,
    owner_id UUID REFERENCES users(id) ON DELETE SET NULL
);

ALTER TABLE user_role_scopes ADD CONSTRAINT fk_user_role_scopes_brand FOREIGN KEY (brand_id) REFERENCES brands(id) ON DELETE CASCADE;

CREATE TABLE brand_documents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    brand_id UUID NOT NULL REFERENCES brands(id) ON DELETE CASCADE,
    document_type brand_document_type_enum NOT NULL,
    document_number VARCHAR(100),
    legal_representative_name VARCHAR(100),
    issue_date DATE,
    expiry_date DATE,
    verification_status verification_status_enum NOT NULL DEFAULT 'PENDING',
    document_note TEXT,
    verified_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    verified_by UUID REFERENCES users(id) ON DELETE SET NULL,
    UNIQUE (brand_id, document_type)
);

CREATE TABLE verification_media (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    brand_document_id UUID REFERENCES brand_documents(id) ON DELETE CASCADE,
    file_url VARCHAR(500) NOT NULL,
    file_type media_type_enum NOT NULL
);

CREATE TABLE status_action_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    entity_type entity_type_enum NOT NULL,
    entity_id UUID NOT NULL,
    previous_status VARCHAR(50),
    next_status VARCHAR(50) NOT NULL,
    action_description TEXT,
    action_by UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP
);
