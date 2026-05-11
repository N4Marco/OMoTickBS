-- V3: Add rejection_message to brands and cinemas
-- Lưu lý do reject của Admin, trả về DRAFT kèm message để client sửa.

ALTER TABLE brands ADD COLUMN rejection_message TEXT;
ALTER TABLE cinemas ADD COLUMN rejection_message TEXT;
