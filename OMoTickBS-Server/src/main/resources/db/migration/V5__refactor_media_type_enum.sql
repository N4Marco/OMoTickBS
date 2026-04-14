-- ─── Drop type video trong media_type_enum và bảng verification_media sau đó tạo lại ───

DROP TABLE IF EXISTS verification_media;

DROP TYPE IF EXISTS media_type_enum;

CREATE TYPE media_type_enum AS ENUM (
    'IMAGE',
    'PDF'
);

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