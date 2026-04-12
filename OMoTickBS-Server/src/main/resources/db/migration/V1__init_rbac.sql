-- ==============================================================================
-- V1: RBAC — roles, permissions, role_permissions + seed data
-- ==============================================================================

CREATE TYPE permission_action_enum AS ENUM (
    'CREATE', 'READ', 'UPDATE', 'DELETE', 'APPROVE', 'REJECT'
);

-- ─── Roles ────────────────────────────────────────────────────────────────────
CREATE TABLE roles (
    role_id     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    role_name   VARCHAR(50) UNIQUE NOT NULL,
    description TEXT
);

-- ─── Permissions ──────────────────────────────────────────────────────────────
CREATE TABLE permissions (
    permission_id     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    permission_action permission_action_enum NOT NULL,
    UNIQUE(permission_action)
);

-- ─── Role → Permission mapping ────────────────────────────────────────────────
CREATE TABLE role_permissions (
    role_permissions_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    role_id             UUID NOT NULL REFERENCES roles(role_id) ON DELETE CASCADE,
    permission_id       UUID NOT NULL REFERENCES permissions(permission_id) ON DELETE CASCADE,
    UNIQUE(role_id, permission_id)
);

-- ─── Seed: Roles ──────────────────────────────────────────────────────────────
INSERT INTO roles (role_id, role_name, description) VALUES
    ('00000000-0000-0000-0000-000000000001', 'SUPER_ADMIN',    N'Quản trị nền tảng'),
    ('00000000-0000-0000-0000-000000000002', 'BRAND_ADMIN',    N'Quản trị chuỗi rạp'),
    ('00000000-0000-0000-0000-000000000003', 'CINEMA_MANAGER', N'Quản lý rạp chi nhánh'),
    ('00000000-0000-0000-0000-000000000004', 'MEMBER',         N'Thành viên đã đăng ký');

-- ─── Seed: Permissions ────────────────────────────────────────────────────────
INSERT INTO permissions (permission_id, permission_action) VALUES
    ('10000000-0000-0000-0000-000000000001', 'CREATE'),
    ('10000000-0000-0000-0000-000000000002', 'READ'),
    ('10000000-0000-0000-0000-000000000003', 'UPDATE'),
    ('10000000-0000-0000-0000-000000000004', 'DELETE'),
    ('10000000-0000-0000-0000-000000000005', 'APPROVE'),
    ('10000000-0000-0000-0000-000000000006', 'REJECT');

-- ─── Seed: Role-Permission mappings ──────────────────────────────────────────
-- SUPER_ADMIN: ALL permissions
INSERT INTO role_permissions (role_id, permission_id) VALUES
    ('00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000001'),
    ('00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000002'),
    ('00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003'),
    ('00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000004'),
    ('00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000005'),
    ('00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000006');

-- BRAND_ADMIN: CREATE, READ, UPDATE, DELETE (own resources)
INSERT INTO role_permissions (role_id, permission_id) VALUES
    ('00000000-0000-0000-0000-000000000002', '10000000-0000-0000-0000-000000000001'),
    ('00000000-0000-0000-0000-000000000002', '10000000-0000-0000-0000-000000000002'),
    ('00000000-0000-0000-0000-000000000002', '10000000-0000-0000-0000-000000000003'),
    ('00000000-0000-0000-0000-000000000002', '10000000-0000-0000-0000-000000000004');

-- CINEMA_MANAGER: CREATE, READ, UPDATE (own cinema resources)
INSERT INTO role_permissions (role_id, permission_id) VALUES
    ('00000000-0000-0000-0000-000000000003', '10000000-0000-0000-0000-000000000001'),
    ('00000000-0000-0000-0000-000000000003', '10000000-0000-0000-0000-000000000002'),
    ('00000000-0000-0000-0000-000000000003', '10000000-0000-0000-0000-000000000003');

-- MEMBER: READ only
INSERT INTO role_permissions (role_id, permission_id) VALUES
    ('00000000-0000-0000-0000-000000000004', '10000000-0000-0000-0000-000000000002');
