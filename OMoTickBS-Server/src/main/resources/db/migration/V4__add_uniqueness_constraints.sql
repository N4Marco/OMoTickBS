-- Thêm partial UNIQUE index: trong 1 brand, chỉ có đúng 1 row is_primary = true.
CREATE UNIQUE INDEX uq_cinemas_brand_primary
    ON cinemas (brand_id)
    WHERE is_primary = TRUE;
