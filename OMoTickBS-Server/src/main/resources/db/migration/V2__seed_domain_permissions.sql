-- ============================================================================
-- V2: REDESIGN PERMISSIONS TABLE — OMoTickBS
-- Format: resource:action (ví dụ: brand:approve, cinema:create)
-- Bảng permissions: permission_id | resource | action | code | description
-- ============================================================================

TRUNCATE TABLE role_permissions, permissions RESTART IDENTITY CASCADE;
ALTER TABLE permissions
    DROP COLUMN IF EXISTS permission_action,
    DROP COLUMN IF EXISTS permission_name;
ALTER TABLE permissions
    ADD COLUMN resource    VARCHAR(50)  NOT NULL DEFAULT '',
    ADD COLUMN action      VARCHAR(50)  NOT NULL DEFAULT '',
    ADD COLUMN code        VARCHAR(100) NOT NULL DEFAULT '',
    ADD COLUMN description TEXT;
ALTER TABLE permissions ALTER COLUMN resource DROP DEFAULT;
ALTER TABLE permissions ALTER COLUMN action   DROP DEFAULT;
ALTER TABLE permissions ALTER COLUMN code     DROP DEFAULT;

-- Unique constraint trên code (authority string)
ALTER TABLE permissions ADD CONSTRAINT uq_permission_code UNIQUE (code);

-- Xoá enum type cũ nếu tồn tại
DROP TYPE IF EXISTS permission_action_enum CASCADE;

-- ============================================================================
-- 3. SEED PERMISSIONS (resource:action format)
--    resource: viết HOA  |  action: viết HOA  |  code: viết thường
-- ============================================================================
INSERT INTO permissions (permission_id, resource, action, code, description) VALUES

    -- BRAND domain
    ('20000000-0000-0000-0000-000000000001', 'BRAND', 'APPROVE',  'brand:approve',  'Duyệt hồ sơ đăng ký Brand'),
    ('20000000-0000-0000-0000-000000000002', 'BRAND', 'REJECT',   'brand:reject',   'Từ chối hồ sơ đăng ký Brand'),
    ('20000000-0000-0000-0000-000000000003', 'BRAND', 'READ',     'brand:read',     'Xem danh sách và chi tiết Brand (admin)'),
    ('20000000-0000-0000-0000-000000000004', 'BRAND', 'UPDATE',   'brand:update',   'Chỉnh sửa thông tin Brand'),
    ('20000000-0000-0000-0000-000000000005', 'BRAND', 'CREATE',   'brand:create',   'Tạo hồ sơ Brand mới'),

    -- KYB domain (Cinema Know-Your-Business review)
    ('20000000-0000-0000-0000-000000000010', 'KYB',   'APPROVE',  'kyb:approve',    'Duyệt hồ sơ KYB Cinema'),
    ('20000000-0000-0000-0000-000000000011', 'KYB',   'REJECT',   'kyb:reject',     'Từ chối hồ sơ KYB Cinema'),
    ('20000000-0000-0000-0000-000000000012', 'KYB',   'READ',     'kyb:read',       'Xem hàng chờ và chi tiết KYB (admin)'),

    -- CINEMA domain
    ('20000000-0000-0000-0000-000000000020', 'CINEMA','CREATE',   'cinema:create',  'Tạo rạp chiếu phim mới'),
    ('20000000-0000-0000-0000-000000000021', 'CINEMA','READ',     'cinema:read',    'Xem danh sách và thông tin rạp'),
    ('20000000-0000-0000-0000-000000000022', 'CINEMA','UPDATE',   'cinema:update',  'Chỉnh sửa thông tin rạp'),
    ('20000000-0000-0000-0000-000000000023', 'CINEMA','DELETE',   'cinema:delete',  'Đóng/xoá rạp chiếu phim'),

    -- USER domain
    ('20000000-0000-0000-0000-000000000030', 'USER',  'READ',     'user:read',      'Xem danh sách người dùng (admin)'),
    ('20000000-0000-0000-0000-000000000031', 'USER',  'UPDATE',   'user:update',    'Chỉnh sửa thông tin người dùng'),

    -- MOVIE domain
    ('20000000-0000-0000-0000-000000000040', 'MOVIE', 'CREATE',   'movie:create',   'Tạo phim mới'),
    ('20000000-0000-0000-0000-000000000041', 'MOVIE', 'READ',     'movie:read',     'Xem danh sách phim'),
    ('20000000-0000-0000-0000-000000000042', 'MOVIE', 'UPDATE',   'movie:update',   'Chỉnh sửa thông tin phim'),
    ('20000000-0000-0000-0000-000000000043', 'MOVIE', 'APPROVE',  'movie:approve',  'Duyệt phim để phát hành'),

    -- BOOKING domain
    ('20000000-0000-0000-0000-000000000050', 'BOOKING','READ',    'booking:read',   'Xem lịch sử đặt vé'),
    ('20000000-0000-0000-0000-000000000051', 'BOOKING','UPDATE',  'booking:update', 'Cập nhật trạng thái đặt vé / check-in');

-- ============================================================================
-- 4. GÁN PERMISSIONS CHO ROLES
-- ============================================================================

-- SUPER_ADMIN: tất cả permissions
INSERT INTO role_permissions (role_id, permission_id) VALUES
    ('00000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000001'),  -- brand:approve
    ('00000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000002'),  -- brand:reject
    ('00000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000003'),  -- brand:read
    ('00000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000004'),  -- brand:update
    ('00000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000005'),  -- brand:create
    ('00000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000010'),  -- kyb:approve
    ('00000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000011'),  -- kyb:reject
    ('00000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000012'),  -- kyb:read
    ('00000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000020'),  -- cinema:create
    ('00000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000021'),  -- cinema:read
    ('00000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000022'),  -- cinema:update
    ('00000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000023'),  -- cinema:delete
    ('00000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000030'),  -- user:read
    ('00000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000031'),  -- user:update
    ('00000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000040'),  -- movie:create
    ('00000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000041'),  -- movie:read
    ('00000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000042'),  -- movie:update
    ('00000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000043'),  -- movie:approve
    ('00000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000050'),  -- booking:read
    ('00000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000051')   -- booking:update
ON CONFLICT (role_id, permission_id) DO NOTHING;

-- BRAND_ADMIN: quản lý brand, cinema, movie, booking trong scope của mình
INSERT INTO role_permissions (role_id, permission_id) VALUES
    ('00000000-0000-0000-0000-000000000002', '20000000-0000-0000-0000-000000000003'),  -- brand:read
    ('00000000-0000-0000-0000-000000000002', '20000000-0000-0000-0000-000000000004'),  -- brand:update
    ('00000000-0000-0000-0000-000000000002', '20000000-0000-0000-0000-000000000005'),  -- brand:create
    ('00000000-0000-0000-0000-000000000002', '20000000-0000-0000-0000-000000000020'),  -- cinema:create
    ('00000000-0000-0000-0000-000000000002', '20000000-0000-0000-0000-000000000021'),  -- cinema:read
    ('00000000-0000-0000-0000-000000000002', '20000000-0000-0000-0000-000000000022'),  -- cinema:update
    ('00000000-0000-0000-0000-000000000002', '20000000-0000-0000-0000-000000000041'),  -- movie:read
    ('00000000-0000-0000-0000-000000000002', '20000000-0000-0000-0000-000000000050'),  -- booking:read
    ('00000000-0000-0000-0000-000000000002', '20000000-0000-0000-0000-000000000051')   -- booking:update
ON CONFLICT (role_id, permission_id) DO NOTHING;

-- CINEMA_MANAGER: quản lý rạp và suất chiếu trong scope của mình
INSERT INTO role_permissions (role_id, permission_id) VALUES
    ('00000000-0000-0000-0000-000000000003', '20000000-0000-0000-0000-000000000021'),  -- cinema:read
    ('00000000-0000-0000-0000-000000000003', '20000000-0000-0000-0000-000000000022'),  -- cinema:update
    ('00000000-0000-0000-0000-000000000003', '20000000-0000-0000-0000-000000000041'),  -- movie:read
    ('00000000-0000-0000-0000-000000000003', '20000000-0000-0000-0000-000000000050'),  -- booking:read
    ('00000000-0000-0000-0000-000000000003', '20000000-0000-0000-0000-000000000051')   -- booking:update
ON CONFLICT (role_id, permission_id) DO NOTHING;

-- MEMBER: xem thông tin cơ bản, quản lý booking của bản thân
INSERT INTO role_permissions (role_id, permission_id) VALUES
    ('00000000-0000-0000-0000-000000000004', '20000000-0000-0000-0000-000000000041'),  -- movie:read
    ('00000000-0000-0000-0000-000000000004', '20000000-0000-0000-0000-000000000050')   -- booking:read
ON CONFLICT (role_id, permission_id) DO NOTHING;

-- TICKET_STAFF: chỉ xem booking để check-in
INSERT INTO role_permissions (role_id, permission_id) VALUES
    ('00000000-0000-0000-0000-000000000005', '20000000-0000-0000-0000-000000000050'),  -- booking:read
    ('00000000-0000-0000-0000-000000000005', '20000000-0000-0000-0000-000000000051')   -- booking:update (check-in)
ON CONFLICT (role_id, permission_id) DO NOTHING;
