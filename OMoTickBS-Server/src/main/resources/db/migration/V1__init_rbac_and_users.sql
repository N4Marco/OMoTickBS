CREATE TABLE roles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    role_name VARCHAR(50) UNIQUE NOT NULL,
    description VARCHAR(255)
);

CREATE TABLE permissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    resource VARCHAR(50) NOT NULL,
    action VARCHAR(50) NOT NULL,
    code VARCHAR(100) UNIQUE NOT NULL,
    description VARCHAR(255)
);

CREATE TABLE role_permissions (
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id UUID NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email VARCHAR(255) UNIQUE NOT NULL,
    phone VARCHAR(15) UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    avatar_url VARCHAR(500),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE user_role_scopes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    brand_id UUID,
    cinema_id UUID,
    assigned_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO roles (id, role_name, description) VALUES
    ('00000000-0000-0000-0000-000000000001', 'SUPER_ADMIN',    'Quản trị hệ thống'),
    ('00000000-0000-0000-0000-000000000002', 'BRAND_ADMIN',    'Quản trị chuỗi rạp'),
    ('00000000-0000-0000-0000-000000000003', 'CINEMA_MANAGER', 'Quản lý rạp chi nhánh'),
    ('00000000-0000-0000-0000-000000000004', 'MEMBER',         'Thành viên đã đăng ký'),
    ('00000000-0000-0000-0000-000000000005', 'TICKET_STAFF',   'Nhân viên soát vé tại rạp');

INSERT INTO permissions (id, resource, action, code, description) VALUES
    -- BRAND domain
    ('20000000-0000-0000-0000-000000000001', 'BRAND',      'UPDATE', 'brand:read',       'Đọc thông tin hãng'),
    ('20000000-0000-0000-0000-000000000002', 'BRAND',      'UPDATE', 'brand:update',     'Chỉnh sửa thông tin hãng'),
    ('20000000-0000-0000-0000-000000000003', 'BRAND_DOC',  'UPDATE', 'brand_doc:update', 'Chỉnh sửa thông tin pháp lý cho các loại tài liệu hãng'),
    ('20000000-0000-0000-0000-000000000004', 'BRAND_DASH', 'READ',   'brand_dash:read',  'Đọc thông tin thống kê hãng'),
    ('20000000-0000-0000-0000-000000000005', 'BRAND_LOG',  'READ',   'brand_log:read',  'Đọc thông tin log hãng'),

    -- KYB domain
    ('20000000-0000-0000-0000-000000000010', 'KYB', 'READ',    'kyb:read',    'Xem hàng chờ review KYB'),
    ('20000000-0000-0000-0000-000000000011', 'KYB', 'REVIEW', 'kyb:review', 'Review hồ sơ KYB'),

    -- CINEMA domain
    ('20000000-0000-0000-0000-000000000020', 'CINEMA',      'CREATE', 'cinema:create',     'Tạo hồ sơ rạp mới'),
    ('20000000-0000-0000-0000-000000000021', 'CINEMA',      'READ',   'cinema:read',       'Xem thông tin rạp'),
    ('20000000-0000-0000-0000-000000000022', 'CINEMA',      'UPDATE', 'cinema:update',     'Chỉnh sửa thông tin rạp'),
    ('20000000-0000-0000-0000-000000000023', 'CINEMA_DOC',  'UPDATE', 'cinema_doc:update', 'Chỉnh sửa thông tin pháp lý cho các loại tài liệu rạp'),
    ('20000000-0000-0000-0000-000000000024', 'CINEMA_DASH', 'READ',   'cinema_dash:read',  'Đọc thông tin thống kê rạp'),
    ('20000000-0000-0000-0000-000000000025', 'CINEMA_LOG',  'READ',   'cinema_log:read',   'Đọc thông tin log rạp');

INSERT INTO role_permissions (role_id, permission_id) VALUES
    -- SUPER_ADMIN: xem hàng chờ và review hồ sơ
    ('00000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000010'),
    ('00000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000011'),
    -- BRAND_ADMIN: brand:read, brand:update, brand_doc:update, brand_dash:read, brand_log:read, cinema:create
    ('00000000-0000-0000-0000-000000000002', '20000000-0000-0000-0000-000000000001'),
    ('00000000-0000-0000-0000-000000000002', '20000000-0000-0000-0000-000000000002'),
    ('00000000-0000-0000-0000-000000000002', '20000000-0000-0000-0000-000000000003'),
    ('00000000-0000-0000-0000-000000000002', '20000000-0000-0000-0000-000000000004'),
    ('00000000-0000-0000-0000-000000000002', '20000000-0000-0000-0000-000000000005'),
    ('00000000-0000-0000-0000-000000000002', '20000000-0000-0000-0000-000000000020'),
    -- CINEMA_MANAGER: cinema:read, cinema:update, cinema_doc:update, cinema_dash:read, cinema_log:read
    ('00000000-0000-0000-0000-000000000003', '20000000-0000-0000-0000-000000000021'),
    ('00000000-0000-0000-0000-000000000003', '20000000-0000-0000-0000-000000000022'),
    ('00000000-0000-0000-0000-000000000003', '20000000-0000-0000-0000-000000000023'),
    ('00000000-0000-0000-0000-000000000003', '20000000-0000-0000-0000-000000000024'),
    ('00000000-0000-0000-0000-000000000003', '20000000-0000-0000-0000-000000000025');
