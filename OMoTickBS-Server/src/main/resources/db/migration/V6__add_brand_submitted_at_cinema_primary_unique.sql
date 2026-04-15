-- ==============================================================================
-- V6: Thêm submitted_at cho brands + ràng buộc rạp chính duy nhất per brand
-- ==============================================================================

-- ─── 1. Cột submitted_at (NULL khi brand còn DRAFT) ──────────────────────────
ALTER TABLE brands
    ADD COLUMN submitted_at TIMESTAMPTZ;

-- ─── 2. Unique partial index: chỉ 1 rạp is_primary = true cho mỗi brand ─────
--    Partial index cho phép nhiều is_primary = false mà không vi phạm ràng buộc.
CREATE UNIQUE INDEX idx_cinemas_one_primary_per_brand
    ON cinemas (brand_id)
    WHERE is_primary = TRUE;
