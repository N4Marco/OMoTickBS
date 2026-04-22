-- ==============================================================================
-- 1. NHÓM BẢNG NGƯỜI DÙNG & PHÂN QUYỀN (RBAC)
-- ==============================================================================

CREATE TABLE users (
    user_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email VARCHAR(50) UNIQUE NOT NULL,
    phone VARCHAR(11) UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE roles (
    role_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    role_name VARCHAR(50) UNIQUE NOT NULL,
    description TEXT
);

CREATE TYPE permission_action_enum AS ENUM (
    'CREATE', 'READ', 'UPDATE', 'DELETE', 'APPROVE', 'REJECT'
);
CREATE TABLE permissions (
    permission_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    permission_action permission_action_enum NOT NULL
);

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
    owner_id UUID REFERENCES users(user_id) ON DELETE SET NULL,
    status brand_status_enum DEFAULT 'DRAFT',
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE TYPE cinema_status_enum AS ENUM (
    'DRAFT',         -- Đang cấu hình hạ tầng trước khi nộp KYB
    'PENDING',       -- Đã nộp KYB, chờ Super Admin duyệt
    'ACTIVE',        -- KYB đã duyệt toàn phần, đang hoạt động bình thường
    'CLOSED'         -- Đóng cửa vĩnh viễn
);
CREATE TABLE cinemas (
    cinema_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    brand_id UUID NOT NULL REFERENCES brands(brand_id) ON DELETE RESTRICT,
    name VARCHAR(100) NOT NULL,
    address TEXT NOT NULL,
    province_name VARCHAR(100) NOT NULL,
    lat DECIMAL(10, 8) NOT NULL,
    long DECIMAL(11, 8) NOT NULL,
    hotline VARCHAR(20),
    status cinema_status_enum DEFAULT 'PENDING',
    is_primary BOOLEAN DEFAULT FALSE,              -- Rạp chính của chuỗi (mỗi brand có 1)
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

CREATE TYPE brand_document_type_enum AS ENUM (
    'BUSINESS_REGISTRATION_CERTIFICATE',  -- Giấy chứng nhận đăng ký doanh nghiệp (GCNĐKDN)
    'FILM_SCREENING_LICENSE',             -- Giấy phép chiếu phim (cấp cho công ty)
    'TRADEMARK_CERTIFICATE'               -- Giấy chứng nhận nhãn hiệu SHTT
);
CREATE TYPE verification_status_enum AS ENUM (
    'PENDING',                -- Chờ Super Admin xem xét
    'VERIFIED',               -- Duyệt toàn phần
    'REJECTED'                -- Từ chối (có lý do)
);
CREATE TABLE brand_documents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    brand_id UUID NOT NULL REFERENCES brands(brand_id) ON DELETE CASCADE,
    document_type brand_document_type_enum NOT NULL,
    document_number VARCHAR(100),
    legal_representative_name VARCHAR(100),
    issue_date DATE,
    expiry_date DATE,
    verification_status verification_status_enum DEFAULT 'PENDING',
    document_note TEXT,
    verified_by UUID REFERENCES users(user_id) ON DELETE SET NULL,
    verified_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (brand_id, document_type)   -- Mỗi brand chỉ có 1 bản của mỗi loại
);

CREATE TYPE cinema_document_type_enum AS ENUM (
    'BRANCH_BUSINESS_CERTIFICATE',  -- Giấy CN chi nhánh / địa điểm kinh doanh
    'FIRE_SAFETY_CERTIFICATE',      -- Giấy CN PCCC (địa điểm)
    'FOOD_SAFETY_LICENSE',          -- Giấy phép ATTP (nếu có F&B)
    'PREMISES_LEASE_CONTRACT',      -- Hợp đồng thuê mặt bằng
    'CINEMA_LOCATION_LICENSE'       -- Giấy phép địa điểm chiếu phim (nếu yêu cầu)
);
CREATE TABLE cinema_documents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cinema_id UUID NOT NULL REFERENCES cinemas(cinema_id) ON DELETE CASCADE,
    document_type cinema_document_type_enum NOT NULL,
    document_number VARCHAR(100),       -- NULL = không áp dụng (dành cho loại tùy chọn)
    legal_representative_name VARCHAR(100),
    issue_date DATE,
    expiry_date DATE,
    verification_status verification_status_enum DEFAULT 'PENDING',
    conditions_note TEXT,               -- Điều kiện còn thiếu khi CONDITIONALLY_APPROVED
    document_note TEXT,
    verified_by UUID REFERENCES users(user_id) ON DELETE SET NULL,
    verified_at TIMESTAMP WITH TIME ZONE,
    submission_version INT NOT NULL DEFAULT 1, -- Tăng mỗi lần Brand Admin nộp lại
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE TYPE media_type_enum AS ENUM (
    'IMAGE', 'PDF'
);
CREATE TABLE verification_media (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    brand_document_id UUID REFERENCES brand_documents(id) ON DELETE CASCADE,
    cinema_document_id UUID REFERENCES cinema_documents(id) ON DELETE CASCADE,
    file_url VARCHAR(255) NOT NULL,
    file_type media_type_enum NOT NULL,
    CONSTRAINT exactly_one_parent CHECK (
        (brand_document_id IS NOT NULL)::int + (cinema_document_id IS NOT NULL)::int = 1
    )
);

-- ==============================================================================
-- 5. BẢNG NHẬT KÝ HOẠT ĐỘNG (AUDIT TRAIL)
-- ==============================================================================

CREATE TYPE entity_type AS ENUM (
    'BRAND', 'CINEMA', 'BOOKING', 'PROMOTION', 'CONFIG'
);
CREATE TABLE status_action_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    entity_type entity_type NOT NULL,
    entity_id UUID NOT NULL,
    previous_status VARCHAR(50),
    next_status VARCHAR(50) NOT NULL,
    action_description TEXT,
    action_by UUID REFERENCES users(user_id) ON DELETE SET NULL,
    cinema_id UUID REFERENCES cinemas(cinema_id) ON DELETE SET NULL,
    extra_data JSONB,                                                  -- dữ liệu phụ tùy loại log
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE audit_alert_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    alert_type VARCHAR(100) NOT NULL,
    booking_id UUID REFERENCES bookings(booking_id) ON DELETE SET NULL,
    gateway_transaction_id VARCHAR(255),
    description TEXT,
    resolved BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- ==============================================================================
-- INDEXES TỐI ƯU TRUY VẤN (RBAC + CINEMA)
-- ==============================================================================
CREATE INDEX idx_user_role_scopes_user ON user_role_scopes(user_id);
CREATE INDEX idx_user_role_scopes_cinema ON user_role_scopes(cinema_id);
CREATE INDEX idx_cinemas_lat_long ON cinemas(lat, long);
CREATE INDEX idx_cinemas_brand_status ON cinemas(brand_id, status);
CREATE INDEX idx_cinemas_is_primary ON cinemas(brand_id, is_primary) WHERE is_primary = TRUE;
CREATE INDEX idx_brand_documents_brand ON brand_documents(brand_id);
CREATE INDEX idx_cinema_documents_cinema ON cinema_documents(cinema_id);
CREATE INDEX idx_cinema_documents_version ON cinema_documents(cinema_id, submission_version DESC);
CREATE INDEX idx_status_logs_entity ON status_action_logs(entity_type, entity_id);
CREATE INDEX idx_audit_alerts_booking ON audit_alert_logs(booking_id);
CREATE INDEX idx_audit_alerts_unresolved ON audit_alert_logs(resolved) WHERE resolved = FALSE;

-- ==============================================================================
-- 6. NHÓM BẢNG PHIM & DANH MỤC (MOVIE CATALOG)
-- ==============================================================================

CREATE TYPE age_rating_enum AS ENUM ('G', 'PG', 'PG_13', 'R', 'NC_17');
CREATE TYPE movie_status_enum AS ENUM ('DRAFT', 'PUBLISHED', 'UNPUBLISHED');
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

CREATE TABLE genres (
    genre_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) UNIQUE NOT NULL
);

CREATE TABLE movie_genres (
    movie_id UUID NOT NULL REFERENCES movies(movie_id) ON DELETE CASCADE,
    genre_id UUID NOT NULL REFERENCES genres(genre_id) ON DELETE CASCADE,
    PRIMARY KEY (movie_id, genre_id)
);

CREATE TABLE brand_movies (
    brand_movie_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    brand_id UUID NOT NULL REFERENCES brands(brand_id) ON DELETE CASCADE,
    movie_id UUID NOT NULL REFERENCES movies(movie_id) ON DELETE CASCADE,
    pulled_by UUID REFERENCES users(user_id) ON DELETE SET NULL,
    pulled_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (brand_id, movie_id)
);

CREATE TYPE cinema_movie_assignment_status_enum AS ENUM ('ASSIGNED', 'COMPLETED', 'REVOKED');
CREATE TABLE cinema_movies (
    cinema_movie_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cinema_id UUID NOT NULL REFERENCES cinemas(cinema_id) ON DELETE CASCADE,
    movie_id UUID NOT NULL REFERENCES movies(movie_id) ON DELETE CASCADE,
    assigned_by UUID REFERENCES users(user_id) ON DELETE SET NULL,
    assigned_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    start_date DATE,                               -- Từ ngày được phép mở bán
    end_date DATE,                                 -- Đến ngày (hết hiệu lực)
    min_showtimes_per_day INT DEFAULT 0,           -- Chỉ tiêu tối thiểu số suất/ngày
    assignment_status cinema_movie_assignment_status_enum DEFAULT 'ASSIGNED',
    note TEXT,                                     -- Chỉ thị đặc biệt từ Brand Admin
    UNIQUE (cinema_id, movie_id)
);

-- ==============================================================================
-- 7. NHÓM BẢNG PHÒNG CHIẾU & GHẾ (ROOMS & SEATS)
-- ==============================================================================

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

CREATE TABLE seat_types (
    seat_type_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cinema_id UUID NOT NULL REFERENCES cinemas(cinema_id) ON DELETE CASCADE,
    name VARCHAR(100) NOT NULL,                   -- Ví dụ: Standard, VIP, Couple, IMAX
    color_hex VARCHAR(7) DEFAULT '#4CAF50',        -- Màu hiển thị trên seat map
    base_price BIGINT NOT NULL CHECK (base_price >= 0),
    description TEXT,
    UNIQUE (cinema_id, name)
);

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
CREATE TABLE screenings (
    screening_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cinema_id UUID NOT NULL REFERENCES cinemas(cinema_id) ON DELETE CASCADE,
    room_id UUID NOT NULL REFERENCES rooms(room_id) ON DELETE RESTRICT,
    movie_id UUID NOT NULL REFERENCES movies(movie_id) ON DELETE RESTRICT,
    start_time TIMESTAMP WITH TIME ZONE NOT NULL,
    end_time TIMESTAMP WITH TIME ZONE NOT NULL,
    status screening_status_enum DEFAULT 'SCHEDULED',
    base_price_override BIGINT,           -- NULL = dùng base_price từ seat_type
    created_by UUID REFERENCES users(user_id) ON DELETE SET NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT no_room_overlap EXCLUDE USING gist (
        room_id WITH =,
        tstzrange(start_time, end_time) WITH &&
    )
);

CREATE TYPE screening_seat_status_enum AS ENUM ('AVAILABLE', 'HELD', 'BOOKED', 'BLOCKED');
CREATE TABLE screening_seat_status (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    screening_id UUID NOT NULL REFERENCES screenings(screening_id) ON DELETE CASCADE,
    seat_id UUID NOT NULL REFERENCES seats(seat_id) ON DELETE CASCADE,
    status screening_seat_status_enum DEFAULT 'AVAILABLE',
    UNIQUE (screening_id, seat_id)
);

-- ==============================================================================
-- 9. NHÓM BẢNG ĐẶT VÉ (BOOKINGS)
-- ==============================================================================

CREATE TYPE booking_status_enum AS ENUM (
    'PENDING_PAYMENT',  -- Đã giữ ghế, chờ thanh toán
    'CONFIRMED',        -- Thanh toán thành công (webhook xác nhận)
    'PAYMENT_FAILED',   -- Thanh toán thất bại
    'EXPIRED',          -- Hết TTL không có webhook thành công
    'CANCELLED',        -- Hủy thủ công (V2)
    'CHECKED_IN'        -- Đã check-in tại rạp bởi Ticket Staff
);

CREATE TABLE bookings (
    booking_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    screening_id UUID NOT NULL REFERENCES screenings(screening_id) ON DELETE RESTRICT,
    user_id UUID REFERENCES users(user_id) ON DELETE SET NULL,
    guest_name VARCHAR(100),
    guest_email VARCHAR(100),
    guest_phone VARCHAR(15),
    status booking_status_enum DEFAULT 'PENDING_PAYMENT',
    subtotal BIGINT NOT NULL,
    discount_amount BIGINT DEFAULT 0,
    final_amount BIGINT NOT NULL,
    voucher_id UUID,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    confirmed_at TIMESTAMP WITH TIME ZONE,
    checked_in_by UUID REFERENCES users(user_id) ON DELETE SET NULL,
    checked_in_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT guest_or_member CHECK (
        (user_id IS NOT NULL) OR (guest_email IS NOT NULL AND guest_phone IS NOT NULL)
    )
);

CREATE TABLE booking_items (
    booking_item_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_id UUID NOT NULL REFERENCES bookings(booking_id) ON DELETE CASCADE,
    seat_id UUID NOT NULL REFERENCES seats(seat_id) ON DELETE RESTRICT,
    seat_type_snapshot VARCHAR(100) NOT NULL,
    price_snapshot BIGINT NOT NULL,
    UNIQUE (booking_id, seat_id)
);

-- ==============================================================================
-- 10. NHÓM BẢNG THANH TOÁN (PAYMENTS)
-- ==============================================================================

CREATE TYPE payment_gateway_enum AS ENUM ('VNPAY', 'MOMO', 'ZALOPAY');
CREATE TYPE payment_status_enum AS ENUM ('INITIATED', 'COMPLETED', 'FAILED', 'REFUNDED');
CREATE TABLE payment_transactions (
    transaction_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_id UUID NOT NULL REFERENCES bookings(booking_id) ON DELETE RESTRICT,
    gateway payment_gateway_enum NOT NULL,
    gateway_transaction_id VARCHAR(255) UNIQUE,    -- ID giao dịch từ phía gateway
    idempotency_key VARCHAR(255) UNIQUE NOT NULL,  -- = booking_id, tránh duplicate
    amount BIGINT NOT NULL,
    currency VARCHAR(10) DEFAULT 'VND',
    status payment_status_enum DEFAULT 'INITIATED',
    initiated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP WITH TIME ZONE
);

CREATE TABLE payment_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    transaction_id UUID REFERENCES payment_transactions(transaction_id) ON DELETE SET NULL,
    gateway payment_gateway_enum NOT NULL,
    gateway_transaction_id VARCHAR(255),
    event_type VARCHAR(50) NOT NULL,
    raw_payload JSONB NOT NULL,
    signature_valid BOOLEAN NOT NULL,
    processed_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- ==============================================================================
-- 11. NHÓM BẢNG LOYALTY & VOUCHER
-- ==============================================================================

CREATE TABLE loyalty_accounts (
    account_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID UNIQUE NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    points INT DEFAULT 0 CHECK (points >= 0),
    lifetime_points INT DEFAULT 0,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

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

CREATE TYPE voucher_type_enum AS ENUM ('LOYALTY_REDEEM', 'EVENT_DISCOUNT', 'ADMIN_ISSUED');
CREATE TYPE voucher_status_enum AS ENUM ('ACTIVE', 'LOCKED', 'USED', 'EXPIRED');
CREATE TABLE vouchers (
    voucher_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(20) UNIQUE NOT NULL,
    type voucher_type_enum NOT NULL,
    user_id UUID REFERENCES users(user_id) ON DELETE CASCADE, -- NULL = public voucher (V2)
    discount_amount BIGINT,
    discount_percent DECIMAL(5, 2),
    min_order_amount BIGINT DEFAULT 0,
    max_discount_cap BIGINT,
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
ALTER TABLE bookings ADD CONSTRAINT fk_booking_voucher
    FOREIGN KEY (voucher_id) REFERENCES vouchers(voucher_id) ON DELETE SET NULL;

-- ==============================================================================
-- 12. NHÓM BẢNG SỰ KIỆN & KHUYẾN MÃI (EVENTS)
-- ==============================================================================

CREATE TYPE event_discount_type_enum AS ENUM ('PERCENTAGE', 'FIXED_AMOUNT');
CREATE TYPE event_status_enum AS ENUM (
    'PENDING',   -- Cinema Manager đề xuất, chờ Brand Admin duyệt
    'APPROVED',  -- Đang hiệu lực (hoặc tự động approve nếu AUTO_APPROVE_PROMOTION = true)
    'REJECTED',  -- Brand Admin từ chối (có lý do)
    'EXPIRED',   -- Hết thời gian hiệu lực
    'DISABLED'   -- Brand Admin hoặc Cinema Manager tắt thủ công
);
CREATE TABLE cinema_events (
    event_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    brand_id UUID REFERENCES brands(brand_id) ON DELETE CASCADE,
    cinema_id UUID REFERENCES cinemas(cinema_id) ON DELETE CASCADE,
    CONSTRAINT has_scope CHECK (brand_id IS NOT NULL OR cinema_id IS NOT NULL),
    name VARCHAR(255) NOT NULL,
    description TEXT,
    proposal_reason TEXT,
    discount_type event_discount_type_enum NOT NULL,
    discount_value BIGINT NOT NULL CHECK (discount_value > 0),
    max_discount_cap BIGINT,
    applies_to_seat_type_id UUID REFERENCES seat_types(seat_type_id) ON DELETE SET NULL,
    valid_from TIMESTAMP WITH TIME ZONE NOT NULL,
    valid_until TIMESTAMP WITH TIME ZONE NOT NULL,
    status event_status_enum DEFAULT 'PENDING',
    review_reason TEXT,
    reviewed_by UUID REFERENCES users(user_id) ON DELETE SET NULL,
    reviewed_at TIMESTAMP WITH TIME ZONE,
    created_by UUID REFERENCES users(user_id) ON DELETE SET NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT valid_date_range CHECK (valid_until > valid_from)
);

-- ==============================================================================
-- 13. BẢNG CẤU HÌNH VẬN HÀNH BRAND (UC-028)
-- ==============================================================================

CREATE TABLE brand_configs (
    config_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    brand_id UUID NOT NULL UNIQUE REFERENCES brands(brand_id) ON DELETE CASCADE,
    seat_hold_ttl_seconds INT NOT NULL DEFAULT 900,          -- Thời gian giữ ghế (giây), mặc định 15 phút
    max_seats_per_order INT NOT NULL DEFAULT 8,              -- Số ghế tối đa mỗi lần đặt
    block_single_seat_at_edge BOOLEAN NOT NULL DEFAULT TRUE,
    block_single_seat_in_middle BOOLEAN NOT NULL DEFAULT TRUE,
    ignore_block_when_occupancy_less_than INT NOT NULL DEFAULT 20, -- % hoặc số ghế, tùy convention
    ignore_rule_before_showtime_minutes INT NOT NULL DEFAULT 30,   -- Bỏ quy tắc khi < X phút trước giờ chiếu
    seat_type_row_exempt JSONB NOT NULL DEFAULT '[]',              -- Mảng seat_type_id không áp dụng quy tắc
    cleaning_buffer_time_minutes INT NOT NULL DEFAULT 15,    -- Thời gian dọn phòng giữa 2 suất
    allow_cinema_promotion BOOLEAN NOT NULL DEFAULT FALSE,   -- Cinema Manager được đề xuất khuyến mãi
    auto_approve_promotion BOOLEAN NOT NULL DEFAULT FALSE,   -- Tự động duyệt không cần Brand Admin
    allow_manager_create_staff BOOLEAN NOT NULL DEFAULT FALSE, -- Cinema Manager được tạo Ticket Staff
    effective_from DATE,                                     -- Ngày có hiệu lực (thường = CURRENT_DATE + 1)
    updated_by UUID REFERENCES users(user_id) ON DELETE SET NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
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

-- Events / Promotions
CREATE INDEX idx_cinema_events_cinema_status ON cinema_events(cinema_id, status, valid_from, valid_until);
CREATE INDEX idx_cinema_events_brand_status ON cinema_events(brand_id, status, valid_from, valid_until);

-- Brand configs
CREATE INDEX idx_brand_configs_brand ON brand_configs(brand_id);

-- Check-in
CREATE INDEX idx_bookings_checked_in ON bookings(checked_in_at) WHERE status = 'CHECKED_IN';

-- Audit alerts
CREATE INDEX idx_audit_alerts_type ON audit_alert_logs(alert_type, resolved);