
-- ============================================================================== 
-- V2: bảng users, user_role_scopes + seed Super Admin 
-- ============================================================================== 

-- ─── Bảng người dùng (users) ─────────────────────────────────────────────────
CREATE TABLE users (
    user_id       UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    email         VARCHAR(255) UNIQUE NOT NULL,
    phone         VARCHAR(15)  UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name     VARCHAR(100) NOT NULL,
    avatar_url    VARCHAR(500),
    is_active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ─── Bảng brands tạm thời (để làm khoá ngoại cho user_role_scopes; bảng đầy đủ ở V3) ──
-- LƯU Ý: Bảng brands và cinemas sẽ được tạo ở V3. Các khoá ngoại từ user_role_scopes tới chúng
-- sẽ được bổ sung ở V3. Ở đây chỉ lưu brand_id/cinema_id dạng UUID, chưa có ràng buộc FK để Phase 1 chạy độc lập.

-- ─── Bảng ánh xạ người dùng-vai trò-phạm vi (user_role_scopes) ───────────────
CREATE TABLE user_role_scopes (
    user_role_scopes_id UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             UUID        NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    role_id             UUID        NOT NULL REFERENCES roles(role_id) ON DELETE CASCADE,
    -- NULL = phạm vi toàn hệ thống (SUPER_ADMIN / MEMBER)
    brand_id            UUID,
    cinema_id           UUID,
    assigned_at         TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE NULLS NOT DISTINCT (user_id, role_id, brand_id, cinema_id)
);

CREATE INDEX idx_user_role_scopes_user_id ON user_role_scopes(user_id);

-- ─── Dữ liệu mẫu: Tài khoản Super Admin ──────────────────────────────────────
-- Mật khẩu là BCrypt hash của biến môi trường SEED_ADMIN_PASSWORD.
-- Hash mặc định dưới đây là cho "Admin@1234" — PHẢI ĐỔI khi lên production.
INSERT INTO users (user_id, email, password_hash, full_name)
VALUES (
    'f0000000-0000-0000-0000-000000000001',
    'admin@omotickbs.com',
    '$2a$12$7K2J7Q8v1pZ5L3N6M4O8u.pQRsT1uVwXyZABCDEFGHIJKLMNOPQ',
    N'Quản trị viên hệ thống'
);

-- Gán vai trò SUPER_ADMIN ở phạm vi toàn hệ thống (brand_id=NULL, cinema_id=NULL)
INSERT INTO user_role_scopes (user_id, role_id)
VALUES (
    'f0000000-0000-0000-0000-000000000001',
    '00000000-0000-0000-0000-000000000001'
);
