# Init
-- ==============================================================================
-- 1. NHÓM BẢNG NGƯỜI DÙNG & PHÂN QUYỀN (RBAC)
-- ==============================================================================

-- Bảng Người dùng
CREATE TABLE users (
    user_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email VARCHAR(50) UNIQUE NOT NULL,
    phone VARCHAR(11) UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Bảng Vai trò
CREATE TABLE roles (
    role_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    role_name VARCHAR(50) UNIQUE NOT NULL,
    description TEXT
);

-- Bảng Quyền hạn (Permissions)
CREATE TYPE permission_action_enum AS ENUM (
    'CREATE', 'READ', 'UPDATE', 'DELETE', 'APPROVE', 'REJECT'
);
CREATE TABLE permissions (
    permission_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    permission_action permission_action_enum NOT NULL
);

-- Bảng trung gian Role - Permission
CREATE TABLE role_permissions (
    role_permissions_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    role_id UUID NOT NULL REFERENCES roles(role_id) ON DELETE CASCADE,
    permission_id UUID NOT NULL REFERENCES permissions(permission_id) ON DELETE CASCADE,
    UNIQUE(role_id, permission_id)
);

-- ==============================================================================
-- 2. NHÓM BẢNG TỔ CHỨC (BRANDS & CINEMAS)
-- ==============================================================================

-- Bảng Chuỗi rạp (Brand)
CREATE TYPE brand_status_enum AS ENUM ('DRAFT', 'PENDING', 'ACTIVE');
CREATE TABLE brands (
    brand_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) UNIQUE NOT NULL,
    logo_url VARCHAR(255),
    description TEXT,
    owner_id UUID REFERENCES users(user_id) ON DELETE SET NULL,  -- tài khoản đối tác tạo brand; sau khi duyệt sẽ được gán thêm role BRAND_ADMIN
    status brand_status_enum DEFAULT 'DRAFT',
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Bảng Cụm rạp (Cinema)
CREATE TYPE cinema_status_enum AS ENUM (
    'PENDING', 'ACTIVE', 'MAINTENANCE', 'SUSPENDED', 'CLOSED'
);
CREATE TABLE cinemas (
    cinema_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    brand_id UUID NOT NULL REFERENCES brands(brand_id) ON DELETE RESTRICT,
    name VARCHAR(100) NOT NULL,
    address TEXT NOT NULL,
    province_name VARCHAR(100) NOT NULL,
    lat DECIMAL(10, 8) NOT NULL,
    long DECIMAL(11, 8) NOT NULL,
    status cinema_status_enum DEFAULT 'PENDING',
    manager_id UUID REFERENCES users(user_id) ON DELETE SET NULL,
    
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- ==============================================================================
-- 3. BẢNG GÁN QUYỀN THEO PHẠM VI (THE CORE LINK)
-- ==============================================================================

CREATE TABLE user_role_scopes (
    user_role_scopes_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    role_id UUID NOT NULL REFERENCES roles(role_id) ON DELETE CASCADE,
    
    brand_id UUID REFERENCES brands(brand_id) ON DELETE SET NULL,
    cinema_id UUID REFERENCES cinemas(cinema_id) ON DELETE SET NULL,
    
    assigned_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    
    UNIQUE NULLS NOT DISTINCT (user_id, role_id, brand_id, cinema_id)
);

-- ==============================================================================
-- 4. NHÓM BẢNG MINH CHỨNG PHÁP LÝ (VERIFICATION & MEDIA)
-- ==============================================================================

-- Bảng Hồ sơ minh chứng pháp lý
CREATE TYPE verification_status_enum AS ENUM (
    'PENDING', 'VERIFIED', 'REJECTED'
);
CREATE TABLE cinema_verification_documents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cinema_id UUID NOT NULL REFERENCES cinemas(cinema_id) ON DELETE CASCADE,
    
    document_type VARCHAR(50) NOT NULL,
    document_number VARCHAR(100),
    legal_representative_name VARCHAR(100),
    issue_date DATE,
    expiry_date DATE,
    
    verification_status verification_status_enum DEFAULT 'PENDING',
    document_note TEXT,
    
    verified_by UUID REFERENCES users(user_id) ON DELETE SET NULL,
    verified_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);
CREATE TYPE document_category_enum AS ENUM (
    'BUSINESS_LICENSE',
    'RENTAL_CONTRACT',
    'MANAGER_ID',
    'OTHER'
);
ALTER TABLE cinema_verification_documents 
ALTER COLUMN document_type TYPE document_category_enum 
USING document_type::text::document_category_enum;

-- Bảng Lưu trữ các file đính kèm (Nhiều ảnh cho 1 hồ sơ)
CREATE TYPE media_type_enum AS ENUM (
    'IMAGE', 'VIDEO', 'PDF'
);
CREATE TABLE verification_media (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    document_id UUID NOT NULL REFERENCES cinema_verification_documents(id) ON DELETE CASCADE,
    file_url VARCHAR(255) NOT NULL,
    file_type media_type_enum NOT NULL,
    document_category VARCHAR(50)
);
CREATE TYPE media_category_enum AS ENUM (
    'BUSINESS_LICENSE_FRONT',  -- Giấy phép KD (Mặt trước/Trang 1)
    'BUSINESS_LICENSE_BACK',   -- Giấy phép KD (Mặt sau/Trang 2)
    'RENTAL_CONTRACT',         -- Hợp đồng thuê mặt bằng
    'MANAGER_ID_FRONT',        -- CCCD Quản lý mặt trước
    'MANAGER_ID_BACK',         -- CCCD Quản lý mặt sau
    'OTHER'                    -- Giấy tờ khác
);
ALTER TABLE verification_media 
ALTER COLUMN document_category TYPE media_category_enum 
USING document_category::text::media_category_enum;

-- ==============================================================================
-- 5. BẢNG NHẬT KÝ HOẠT ĐỘNG (AUDIT TRAIL)
-- ==============================================================================

-- Bảng Ghi chú lịch sử chuyển trạng thái (Polymorphic Design)
CREATE TABLE cinema_status_action_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    
    entity_type VARCHAR(50) NOT NULL,
    entity_id UUID NOT NULL,
    
    previous_status VARCHAR(20),
    next_status VARCHAR(20) NOT NULL,
    
    action_reason TEXT,
    action_by UUID REFERENCES users(user_id) ON DELETE SET NULL,
    
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- ==============================================================================
-- INDEXES TỐI ƯU TRUY VẤN (RBAC + CINEMA)
-- ==============================================================================
CREATE INDEX idx_user_role_scopes_user ON user_role_scopes(user_id);
CREATE INDEX idx_user_role_scopes_cinema ON user_role_scopes(cinema_id);
CREATE INDEX idx_cinemas_lat_long ON cinemas(lat, long);
CREATE INDEX idx_status_logs_entity ON cinema_status_action_logs(entity_type, entity_id);

-- ==============================================================================
-- 6. NHÓM BẢNG PHIM & DANH MỤC (MOVIE CATALOG)
-- ==============================================================================

CREATE TYPE age_rating_enum AS ENUM ('G', 'PG', 'PG_13', 'R', 'NC_17');
CREATE TYPE movie_status_enum AS ENUM ('DRAFT', 'PUBLISHED', 'UNPUBLISHED');

-- Bảng Phim
CREATE TABLE movies (
    movie_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    title VARCHAR(255) NOT NULL,
    original_title VARCHAR(255),
    description TEXT,
    duration_minutes INT NOT NULL CHECK (duration_minutes > 0),
    age_rating age_rating_enum NOT NULL DEFAULT 'PG',
    language VARCHAR(50),
    subtitle_language VARCHAR(50),
    release_date DATE,
    poster_url VARCHAR(500),
    trailer_url VARCHAR(500),
    status movie_status_enum DEFAULT 'DRAFT',
    created_by UUID REFERENCES users(user_id) ON DELETE SET NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Bảng Thể loại phim
CREATE TABLE genres (
    genre_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) UNIQUE NOT NULL
);

-- Bảng trung gian Movie - Genre (N:N)
CREATE TABLE movie_genres (
    movie_id UUID NOT NULL REFERENCES movies(movie_id) ON DELETE CASCADE,
    genre_id UUID NOT NULL REFERENCES genres(genre_id) ON DELETE CASCADE,
    PRIMARY KEY (movie_id, genre_id)
);

-- Bảng Phân bổ phim cho Brand (Brand "pull" phim từ catalog)
CREATE TABLE brand_movies (
    brand_movie_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    brand_id UUID NOT NULL REFERENCES brands(brand_id) ON DELETE CASCADE,
    movie_id UUID NOT NULL REFERENCES movies(movie_id) ON DELETE CASCADE,
    pulled_by UUID REFERENCES users(user_id) ON DELETE SET NULL,
    pulled_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (brand_id, movie_id)
);

-- Bảng Phân bổ phim cho Cinema (Brand Admin phân bổ xuống từng rạp)
CREATE TABLE cinema_movies (
    cinema_movie_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cinema_id UUID NOT NULL REFERENCES cinemas(cinema_id) ON DELETE CASCADE,
    movie_id UUID NOT NULL REFERENCES movies(movie_id) ON DELETE CASCADE,
    assigned_by UUID REFERENCES users(user_id) ON DELETE SET NULL,
    assigned_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (cinema_id, movie_id)
);

-- ==============================================================================
-- 7. NHÓM BẢNG PHÒNG CHIẾU & GHẾ (ROOMS & SEATS)
-- ==============================================================================

-- Bảng Phòng chiếu
CREATE TABLE rooms (
    room_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cinema_id UUID NOT NULL REFERENCES cinemas(cinema_id) ON DELETE CASCADE,
    name VARCHAR(100) NOT NULL,
    total_rows INT NOT NULL CHECK (total_rows > 0),
    total_cols INT NOT NULL CHECK (total_cols > 0),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (cinema_id, name)
);

-- Bảng Loại ghế (Cinema tự định nghĩa)
CREATE TABLE seat_types (
    seat_type_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cinema_id UUID NOT NULL REFERENCES cinemas(cinema_id) ON DELETE CASCADE,
    name VARCHAR(100) NOT NULL,                   -- Ví dụ: Standard, VIP, Couple, IMAX
    color_hex VARCHAR(7) DEFAULT '#4CAF50',        -- Màu hiển thị trên seat map
    base_price DECIMAL(12, 2) NOT NULL CHECK (base_price >= 0),
    description TEXT,
    UNIQUE (cinema_id, name)
);

-- Bảng Ghế ngồi (Physical seats trong phòng)
CREATE TYPE seat_status_base_enum AS ENUM ('ACTIVE', 'INACTIVE', 'MAINTENANCE');

CREATE TABLE seats (
    seat_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    room_id UUID NOT NULL REFERENCES rooms(room_id) ON DELETE CASCADE,
    seat_type_id UUID NOT NULL REFERENCES seat_types(seat_type_id) ON DELETE RESTRICT,
    row_label VARCHAR(5) NOT NULL,                 -- Ví dụ: A, B, C,...
    col_number INT NOT NULL CHECK (col_number > 0),
    seat_label VARCHAR(10) GENERATED ALWAYS AS (row_label || col_number::TEXT) STORED,
    status seat_status_base_enum DEFAULT 'ACTIVE',
    is_couple_seat BOOLEAN DEFAULT FALSE,
    couple_pair_seat_id UUID REFERENCES seats(seat_id), -- Ghế cặp đôi (self-reference)
    UNIQUE (room_id, row_label, col_number)
);

-- ==============================================================================
-- 8. NHÓM BẢNG LỊCH CHIẾU (SCREENINGS)
-- ==============================================================================

CREATE TYPE screening_status_enum AS ENUM ('SCHEDULED', 'ONGOING', 'COMPLETED', 'CANCELLED');

-- Bảng Suất chiếu
CREATE TABLE screenings (
    screening_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cinema_id UUID NOT NULL REFERENCES cinemas(cinema_id) ON DELETE CASCADE,
    room_id UUID NOT NULL REFERENCES rooms(room_id) ON DELETE RESTRICT,
    movie_id UUID NOT NULL REFERENCES movies(movie_id) ON DELETE RESTRICT,
    start_time TIMESTAMP WITH TIME ZONE NOT NULL,
    end_time TIMESTAMP WITH TIME ZONE NOT NULL,
    status screening_status_enum DEFAULT 'SCHEDULED',
    base_price_override DECIMAL(12, 2),           -- NULL = dùng base_price từ seat_type
    created_by UUID REFERENCES users(user_id) ON DELETE SET NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT no_room_overlap EXCLUDE USING gist (
        room_id WITH =,
        tstzrange(start_time, end_time) WITH &&
    )
);

-- Bảng Trạng thái ghế cho từng suất chiếu
CREATE TYPE screening_seat_status_enum AS ENUM ('AVAILABLE', 'HELD', 'BOOKED', 'BLOCKED');

CREATE TABLE screening_seat_status (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    screening_id UUID NOT NULL REFERENCES screenings(screening_id) ON DELETE CASCADE,
    seat_id UUID NOT NULL REFERENCES seats(seat_id) ON DELETE CASCADE,
    status screening_seat_status_enum DEFAULT 'AVAILABLE',
    UNIQUE (screening_id, seat_id)
);

-- NOTE: Trạng thái HELD được quản lý chính bởi Redis (seat:hold:{screeningId}:{seatId})
-- PostgreSQL chỉ persist AVAILABLE / BOOKED / BLOCKED

-- ==============================================================================
-- 9. NHÓM BẢNG ĐẶT VÉ (BOOKINGS)
-- ==============================================================================

CREATE TYPE booking_status_enum AS ENUM (
    'PENDING_PAYMENT', 'CONFIRMED', 'PAYMENT_FAILED', 'EXPIRED', 'CANCELLED'
);

-- Bảng Đặt vé
CREATE TABLE bookings (
    booking_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    screening_id UUID NOT NULL REFERENCES screenings(screening_id) ON DELETE RESTRICT,
    
    -- Member booking (NULL nếu là Guest)
    user_id UUID REFERENCES users(user_id) ON DELETE SET NULL,
    
    -- Guest booking info (NULL nếu là Member)
    guest_name VARCHAR(100),
    guest_email VARCHAR(100),
    guest_phone VARCHAR(15),
    
    status booking_status_enum DEFAULT 'PENDING_PAYMENT',
    
    -- Pricing
    subtotal DECIMAL(12, 2) NOT NULL,
    discount_amount DECIMAL(12, 2) DEFAULT 0,
    final_amount DECIMAL(12, 2) NOT NULL,
    
    -- Voucher áp dụng (nếu có)
    voucher_id UUID,                               -- FK thêm sau khi tạo bảng vouchers
    
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,  -- seat hold expiry = created_at + 15min
    confirmed_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    
    CONSTRAINT guest_or_member CHECK (
        (user_id IS NOT NULL) OR (guest_email IS NOT NULL AND guest_phone IS NOT NULL)
    )
);

-- Bảng Chi tiết ghế trong booking (booking line items)
CREATE TABLE booking_items (
    booking_item_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_id UUID NOT NULL REFERENCES bookings(booking_id) ON DELETE CASCADE,
    seat_id UUID NOT NULL REFERENCES seats(seat_id) ON DELETE RESTRICT,
    seat_type_snapshot VARCHAR(100) NOT NULL,      -- Snapshot tên loại ghế lúc đặt
    price_snapshot DECIMAL(12, 2) NOT NULL,        -- Snapshot giá lúc đặt
    UNIQUE (booking_id, seat_id)
);

-- ==============================================================================
-- 10. NHÓM BẢNG THANH TOÁN (PAYMENTS)
-- ==============================================================================

CREATE TYPE payment_gateway_enum AS ENUM ('VNPAY', 'MOMO', 'ZALOPAY');
CREATE TYPE payment_status_enum AS ENUM ('INITIATED', 'COMPLETED', 'FAILED', 'REFUNDED');

-- Bảng Giao dịch thanh toán
CREATE TABLE payment_transactions (
    transaction_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_id UUID NOT NULL REFERENCES bookings(booking_id) ON DELETE RESTRICT,
    gateway payment_gateway_enum NOT NULL,
    gateway_transaction_id VARCHAR(255) UNIQUE,    -- ID giao dịch từ phía gateway
    idempotency_key VARCHAR(255) UNIQUE NOT NULL,  -- = booking_id, tránh duplicate
    amount DECIMAL(12, 2) NOT NULL,
    currency VARCHAR(10) DEFAULT 'VND',
    status payment_status_enum DEFAULT 'INITIATED',
    initiated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP WITH TIME ZONE
);

-- Bảng Log webhook events từ payment gateways
CREATE TABLE payment_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    transaction_id UUID REFERENCES payment_transactions(transaction_id) ON DELETE SET NULL,
    gateway payment_gateway_enum NOT NULL,
    gateway_transaction_id VARCHAR(255),
    event_type VARCHAR(50) NOT NULL,               -- IPN, RETURN, CALLBACK,...
    raw_payload JSONB NOT NULL,                    -- Toàn bộ payload từ gateway
    signature_valid BOOLEAN NOT NULL,
    processed_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- ==============================================================================
-- 11. NHÓM BẢNG LOYALTY & VOUCHER
-- ==============================================================================

-- Bảng Tài khoản tích điểm của thành viên
CREATE TABLE loyalty_accounts (
    account_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID UNIQUE NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    points INT DEFAULT 0 CHECK (points >= 0),
    lifetime_points INT DEFAULT 0,                 -- Tổng điểm tích lũy mọi thời đại
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Bảng Lịch sử giao dịch điểm
CREATE TYPE loyalty_tx_type_enum AS ENUM ('CREDIT', 'DEBIT');
CREATE TYPE loyalty_tx_reason_enum AS ENUM (
    'BOOKING_REWARD',      -- Cộng điểm sau booking thành công
    'VOUCHER_REDEEM',      -- Trừ điểm khi đổi voucher
    'ADMIN_ADJUSTMENT',    -- Admin điều chỉnh thủ công
    'EXPIRY'               -- Điểm hết hạn (V2)
);

CREATE TABLE loyalty_transactions (
    tx_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    account_id UUID NOT NULL REFERENCES loyalty_accounts(account_id) ON DELETE CASCADE,
    type loyalty_tx_type_enum NOT NULL,
    amount INT NOT NULL CHECK (amount > 0),
    balance_after INT NOT NULL,
    reason loyalty_tx_reason_enum NOT NULL,
    booking_id UUID REFERENCES bookings(booking_id) ON DELETE SET NULL,
    description TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Bảng Voucher
CREATE TYPE voucher_type_enum AS ENUM ('LOYALTY_REDEEM', 'EVENT_DISCOUNT', 'ADMIN_ISSUED');
CREATE TYPE voucher_status_enum AS ENUM ('ACTIVE', 'LOCKED', 'USED', 'EXPIRED');

CREATE TABLE vouchers (
    voucher_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(20) UNIQUE NOT NULL,
    type voucher_type_enum NOT NULL,
    user_id UUID REFERENCES users(user_id) ON DELETE CASCADE, -- NULL = public voucher (V2)
    discount_amount DECIMAL(12, 2),                -- Số tiền giảm cố định (VNĐ)
    discount_percent DECIMAL(5, 2),                -- % giảm (check: chỉ 1 trong 2 có giá trị)
    min_order_amount DECIMAL(12, 2) DEFAULT 0,
    max_discount_cap DECIMAL(12, 2),               -- Giảm tối đa (dùng với discount_percent)
    status voucher_status_enum DEFAULT 'ACTIVE',
    valid_from TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    used_at TIMESTAMP WITH TIME ZONE,
    booking_id UUID REFERENCES bookings(booking_id) ON DELETE SET NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT discount_type_check CHECK (
        (discount_amount IS NOT NULL AND discount_percent IS NULL) OR
        (discount_amount IS NULL AND discount_percent IS NOT NULL)
    )
);

-- Thêm FK voucher_id vào bookings (bị defer do circular reference)
ALTER TABLE bookings ADD CONSTRAINT fk_booking_voucher
    FOREIGN KEY (voucher_id) REFERENCES vouchers(voucher_id) ON DELETE SET NULL;

-- ==============================================================================
-- 12. NHÓM BẢNG SỰ KIỆN & KHUYẾN MÃI (EVENTS)
-- ==============================================================================

CREATE TYPE event_discount_type_enum AS ENUM ('PERCENTAGE', 'FIXED_AMOUNT');

-- Bảng Sự kiện / Khuyến mãi của rạp
CREATE TABLE cinema_events (
    event_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cinema_id UUID NOT NULL REFERENCES cinemas(cinema_id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    discount_type event_discount_type_enum NOT NULL,
    discount_value DECIMAL(12, 2) NOT NULL CHECK (discount_value > 0),
    max_discount_cap DECIMAL(12, 2),               -- Chỉ áp dụng với PERCENTAGE type
    applies_to_seat_type_id UUID REFERENCES seat_types(seat_type_id) ON DELETE SET NULL,
    -- NULL = áp dụng cho tất cả loại ghế
    valid_from TIMESTAMP WITH TIME ZONE NOT NULL,
    valid_until TIMESTAMP WITH TIME ZONE NOT NULL,
    is_active BOOLEAN DEFAULT TRUE,
    created_by UUID REFERENCES users(user_id) ON DELETE SET NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT valid_date_range CHECK (valid_until > valid_from)
);

-- ==============================================================================
-- INDEXES BỔ SUNG (PHASE 2)
-- ==============================================================================

-- Movie catalog
CREATE INDEX idx_movies_status ON movies(status);
CREATE INDEX idx_movies_release_date ON movies(release_date);
CREATE INDEX idx_brand_movies_brand ON brand_movies(brand_id);
CREATE INDEX idx_cinema_movies_cinema ON cinema_movies(cinema_id);

-- Screenings
CREATE INDEX idx_screenings_cinema_start ON screenings(cinema_id, start_time);
CREATE INDEX idx_screenings_movie ON screenings(movie_id);
CREATE INDEX idx_screening_seat_status_screening ON screening_seat_status(screening_id);
CREATE INDEX idx_screening_seat_status_status ON screening_seat_status(status);

-- Bookings
CREATE INDEX idx_bookings_user ON bookings(user_id);
CREATE INDEX idx_bookings_guest_email ON bookings(guest_email);
CREATE INDEX idx_bookings_screening ON bookings(screening_id);
CREATE INDEX idx_bookings_status ON bookings(status);
CREATE INDEX idx_bookings_expires_at ON bookings(expires_at) WHERE status = 'PENDING_PAYMENT';

-- Payments
CREATE INDEX idx_payment_transactions_booking ON payment_transactions(booking_id);
CREATE INDEX idx_payment_events_gateway_txn ON payment_events(gateway_transaction_id);

-- Loyalty
CREATE INDEX idx_loyalty_transactions_account ON loyalty_transactions(account_id);
CREATE INDEX idx_vouchers_user_status ON vouchers(user_id, status);
CREATE INDEX idx_vouchers_code ON vouchers(code);

-- Events
CREATE INDEX idx_cinema_events_cinema_active ON cinema_events(cinema_id, is_active, valid_from, valid_until);

# SEEDANDTEST:
-- ==============================================================================
-- KHỞI TẠO HỆ THỐNG (MASTER DATA & SUPER ADMIN)
-- ==============================================================================
-- Khởi tạo danh mục Quyền hạn (Permissions)
INSERT INTO permissions (permission_action) VALUES 
('CREATE'), ('READ'), ('UPDATE'), ('DELETE'), ('APPROVE'), ('REJECT');

-- Khởi tạo danh mục Vai trò (Roles)
INSERT INTO roles (role_name, description) VALUES 
('SUPER_ADMIN', 'Quản trị viên cấp cao của nền tảng OMoTickBS'),
('BRAND_ADMIN', 'Quản lý toàn bộ các rạp thuộc 1 chuỗi'),
('CINEMA_MANAGER', 'Quản lý vận hành 1 cụm rạp cụ thể');

-- Gán quyền cho Role (VD: SUPER_ADMIN có toàn quyền, CINEMA_MANAGER chỉ có READ, UPDATE)
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.role_id, p.permission_id
FROM roles r, permissions p
WHERE r.role_name = 'SUPER_ADMIN'; -- Cấp full quyền cho Super Admin

-- Tạo tài khoản Super Admin của nền tảng
INSERT INTO users (email, phone, password_hash, full_name) VALUES 
('n4marco@omotick.com', '0784223560', 'hashed_pwd_123', 'Nguyễn Đức Thạch');

-- Gán Role SUPER_ADMIN cho tài khoản này (Global Scope: brand_id và cinema_id đều NULL)
INSERT INTO user_role_scopes (user_id, role_id)
SELECT 
    (SELECT user_id FROM users WHERE phone = '0784223560'),
    (SELECT role_id FROM roles WHERE role_name = 'SUPER_ADMIN');

-- ==============================================================================
-- ĐỐI TÁC ĐĂNG KÝ CHUỖI RẠP (BRAND ONBOARDING)
-- ==============================================================================
BEGIN;
-- PHẦN 1: TẠO THỰC THỂ CHUỖI & NGƯỜI ĐẠI DIỆN CẤP CAO
-- Tạo Chuỗi rạp Galaxy
INSERT INTO brands (name, logo_url) 
VALUES ('Galaxy Cinema', 'https://s3.omotick.com/logos/galaxy.png');

-- Tạo tài khoản cho Giám đốc của Galaxy
INSERT INTO users (email, phone, password_hash, full_name) 
VALUES ('director@galaxy.com.vn', '0988888888', 'hashed_pwd_456', 'Trần Giám Đốc');

-- Gán Role BRAND_ADMIN cho Giám đốc
INSERT INTO user_role_scopes (user_id, role_id, brand_id)
SELECT 
    (SELECT user_id FROM users WHERE email = 'director@galaxy.com.vn'),
    (SELECT role_id FROM roles WHERE role_name = 'BRAND_ADMIN'),
    (SELECT brand_id FROM brands WHERE name = 'Galaxy Cinema');

-- PHẦN 2: TẠO RẠP CHÍNH (HEADQUARTER) & QUẢN LÝ RẠP
-- Tạo rạp chính đầu tiên (Galaxy Nguyễn Du) - Trạng thái PENDING
INSERT INTO cinemas (brand_id, name, address, province_name, lat, long, status)
SELECT 
    (SELECT brand_id FROM brands WHERE name = 'Galaxy Cinema'),
    'Galaxy Nguyễn Du', '116 Nguyễn Du, Quận 1', 'TP.HCM', 10.7745, 106.6970, 'PENDING';

-- Tạo tài khoản cho Quản lý rạp chính
INSERT INTO users (email, phone, password_hash, full_name) 
VALUES ('manager.nguyendu@galaxy.com.vn', '0911112222', 'hashed_pwd_789', 'Lê Quản Lý');

-- Gán Role CINEMA_MANAGER cho Quản lý rạp
INSERT INTO user_role_scopes (user_id, role_id, brand_id, cinema_id)
SELECT 
    (SELECT user_id FROM users WHERE email = 'manager.nguyendu@galaxy.com.vn'),
    (SELECT role_id FROM roles WHERE role_name = 'CINEMA_MANAGER'),
    (SELECT brand_id FROM brands WHERE name = 'Galaxy Cinema'),
    (SELECT cinema_id FROM cinemas WHERE name = 'Galaxy Nguyễn Du');

-- Cập nhật khóa ngoại manager_id ngược lại cho Rạp
UPDATE cinemas 
SET manager_id = (SELECT user_id FROM users WHERE email = 'manager.nguyendu@galaxy.com.vn')
WHERE name = 'Galaxy Nguyễn Du';

-- PHẦN 3: NỘP HỒ SƠ MINH CHỨNG NGAY TRONG LÚC ĐĂNG KÝ
-- Tạo Record Hồ sơ minh chứng pháp lý
INSERT INTO cinema_verification_documents (cinema_id, document_type, document_number, legal_representative_name, issue_date, verification_status, document_note)
SELECT 
    (SELECT cinema_id FROM cinemas WHERE name = 'Galaxy Nguyễn Du'),
    'BUSINESS_LICENSE'::document_category_enum, '0312345678', 'Trần Giám Đốc', '2020-01-01', 'PENDING', 'Hồ sơ mở chuỗi và rạp chính HQ';

-- Đính kèm các hình ảnh minh chứng
INSERT INTO verification_media (document_id, file_url, file_type, document_category)
SELECT 
    (SELECT id FROM cinema_verification_documents WHERE document_number = '0312345678'),
    'https://s3.omotick.com/docs/GPKD_Trang1.jpg', 
    'IMAGE'::media_type_enum, 
    'BUSINESS_LICENSE_FRONT'::media_category_enum
UNION ALL
SELECT 
    (SELECT id FROM cinema_verification_documents WHERE document_number = '0312345678'),
    'https://s3.omotick.com/docs/GPKD_Trang2.jpg', 
    'IMAGE'::media_type_enum, 
    'BUSINESS_LICENSE_BACK'::media_category_enum;

COMMIT;

-- ==============================================================================
-- MỞ RẠP MỚI & DUYỆT HỒ SƠ (CINEMA KYB FLOW)
-- ==============================================================================
BEGIN;
-- PHẦN 1: TẠO RẠP CHI NHÁNH + MANAGER ACCOUNT
-- Giám đốc tạo rạp Galaxy Quang Trung (Trạng thái mặc định là PENDING)
INSERT INTO cinemas (brand_id, name, address, province_name, lat, long, status)
SELECT 
    (SELECT brand_id FROM brands WHERE name = 'Galaxy Cinema'),
    'Galaxy Quang Trung', '116 Quang Trung, Quận 5', 'TP.HCM', 10.8231, 106.6297, 'PENDING';

-- Tạo tài khoản cho Quản lý rạp Quang Trung
INSERT INTO users (email, phone, password_hash, full_name) 
VALUES ('manager.quangtrung@galaxy.com.vn', '0933334444', 'hashed_pwd_789', 'Nguyễn Quản Lý');

-- Gán Role CINEMA_MANAGER, scope gắn chặt vào Rạp Galaxy Quang Trung
INSERT INTO user_role_scopes (user_id, role_id, brand_id, cinema_id)
SELECT 
    (SELECT user_id FROM users WHERE email = 'manager.quangtrung@galaxy.com.vn'),
    (SELECT role_id FROM roles WHERE role_name = 'CINEMA_MANAGER'),
    (SELECT brand_id FROM brands WHERE name = 'Galaxy Cinema'),
    (SELECT cinema_id FROM cinemas WHERE name = 'Galaxy Quang Trung');

-- Cập nhật manager_id cho rạp (Khớp đúng email)
UPDATE cinemas 
SET manager_id = (SELECT user_id FROM users WHERE email = 'manager.quangtrung@galaxy.com.vn')
WHERE name = 'Galaxy Quang Trung';

-- PHẦN 2: NỘP HỒ SƠ PHÁP LÝ CHO CHI NHÁNH MỚI
-- Tạo Record Hồ sơ minh chứng pháp lý (Giấy phép chi nhánh)
INSERT INTO cinema_verification_documents (cinema_id, document_type, document_number, legal_representative_name, issue_date, verification_status, document_note)
SELECT 
    (SELECT cinema_id FROM cinemas WHERE name = 'Galaxy Quang Trung'),
    'BUSINESS_LICENSE'::document_category_enum, '0312345678-001', 'Trần Giám Đốc', '2021-05-15', 'PENDING', 'Hồ sơ xin cấp phép hoạt động rạp Quang Trung, PCCC đã đính kèm.';

-- Đính kèm hình ảnh minh chứng
INSERT INTO verification_media (document_id, file_url, file_type, document_category)
SELECT 
    (SELECT id FROM cinema_verification_documents WHERE document_number = '0312345678-001'),
    'https://s3.omotick.com/docs/quangtrung_GPKD_Trang1.jpg', 
    'IMAGE'::media_type_enum, 
    'BUSINESS_LICENSE_FRONT'::media_category_enum
UNION ALL
SELECT 
    (SELECT id FROM cinema_verification_documents WHERE document_number = '0312345678-001'),
    'https://s3.omotick.com/docs/quangtrung_GPKD_Trang2.jpg', 
    'IMAGE'::media_type_enum,
    'BUSINESS_LICENSE_BACK'::media_category_enum;

COMMIT;

-- =======================================================
-- SUPER ADMIN VÀO DUYỆT HỒ SƠ
-- =======================================================
BEGIN;
-- Super Admin bấm "Duyệt". Hệ thống cập nhật trạng thái hồ sơ thành VERIFIED
UPDATE cinema_verification_documents 
SET verification_status = 'VERIFIED'::verification_status_enum,
    verified_by = (SELECT user_id FROM users WHERE phone = '0784223560'),
    verified_at = CURRENT_TIMESTAMP
WHERE document_number = '0312345678';

-- Đồng thời, kích hoạt Rạp thành ACTIVE
UPDATE cinemas 
SET status = 'ACTIVE'::cinema_status_enum, 
    updated_at = CURRENT_TIMESTAMP
WHERE name = 'Galaxy Nguyễn Du';

-- Ghi Log Audit: Ai đã chuyển trạng thái rạp từ PENDING -> ACTIVE?
INSERT INTO cinema_status_action_logs (entity_type, entity_id, previous_status, next_status, action_reason, action_by)
SELECT 
    'CINEMA',
    (SELECT cinema_id FROM cinemas WHERE name = 'Galaxy Nguyễn Du'),
    'PENDING', 'ACTIVE',
    'Hồ sơ hợp lệ, đủ điều kiện kinh doanh online',
    (SELECT user_id FROM users WHERE email = 'n4marco@omotick.com');

COMMIT;