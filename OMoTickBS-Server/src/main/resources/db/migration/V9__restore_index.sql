CREATE UNIQUE INDEX IF NOT EXISTS idx_cinemas_one_primary_per_brand
    ON cinemas (brand_id)
    WHERE is_primary = TRUE;

DO $$
    BEGIN
        IF NOT EXISTS (
            SELECT 1
            FROM pg_type
            WHERE typname = 'cinema_status_enum'
        ) THEN
            CREATE TYPE cinema_status_enum AS ENUM (
                'DRAFT', 'PENDING', 'ACTIVE', 'MAINTENANCE', 'SUSPENDED', 'CLOSED'
                );
        ELSIF NOT EXISTS (
            SELECT 1
            FROM pg_type t
                     JOIN pg_enum e ON e.enumtypid = t.oid
            WHERE t.typname = 'cinema_status_enum'
              AND e.enumlabel = 'DRAFT'
        ) THEN
            ALTER TYPE cinema_status_enum RENAME TO cinema_status_enum_old;
            CREATE TYPE cinema_status_enum AS ENUM (
                'DRAFT', 'PENDING', 'ACTIVE', 'MAINTENANCE', 'SUSPENDED', 'CLOSED'
                );
            ALTER TABLE cinemas
                ALTER COLUMN status DROP DEFAULT,
                ALTER COLUMN status TYPE cinema_status_enum
                    USING (status::text::cinema_status_enum);
            DROP TYPE cinema_status_enum_old;
        END IF;
    END
$$;
ALTER TABLE cinemas
    ADD COLUMN IF NOT EXISTS is_primary BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE cinemas
    ALTER COLUMN status SET DEFAULT 'DRAFT';
CREATE INDEX IF NOT EXISTS idx_cinemas_brand_id
    ON cinemas (brand_id);
CREATE INDEX IF NOT EXISTS idx_cinemas_manager_id
    ON cinemas (manager_id);
CREATE INDEX IF NOT EXISTS idx_cinemas_status
    ON cinemas (status);
CREATE UNIQUE INDEX IF NOT EXISTS uq_cinemas_one_primary_per_brand
    ON cinemas (brand_id)
    WHERE is_primary = TRUE;