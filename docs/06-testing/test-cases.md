# Test Cases — OMoTickBS

> Format: ID | Tên | Module | Loại | Priority | Input | Expected Output | UC/BL Ref

---

## TC-001 đến TC-010: Booking & Seat Hold

### TC-001 — Seat Hold Thành Công
- **Module:** Booking
- **Loại:** Unit (SeatHoldService)
- **Priority:** CRITICAL
- **Input:** `screeningId` valid, `seatIds` = [E5], user đang đăng nhập
- **Expected:** Redis key `seat:hold:{screeningId}:E5` được set với TTL 900s; trả về booking `PENDING_PAYMENT`
- **Ref:** BL-001, UC-001

---

### TC-002 — Seat Already Held (Concurrent)
- **Module:** Booking
- **Loại:** Unit (SeatHoldService)
- **Priority:** CRITICAL
- **Input:** Redis SETNX returns false cho ghế E5
- **Expected:** `HTTP 409`, errorCode = `ERR_SEAT_ALREADY_HELD`, không tạo booking
- **Ref:** BL-001, EC-001

---

### TC-003 — Partial Seat Hold Rollback
- **Module:** Booking
- **Loại:** Unit (SeatHoldService)
- **Priority:** CRITICAL
- **Input:** Batch [E5, E6, E7]. E5 và E6 hold OK, E7 fail (already held)
- **Expected:** Redis keys của E5 và E6 bị DEL; trả về `HTTP 409`; không tạo booking
- **Ref:** BL-001, EC-001

---

### TC-004 — Exceed Max Seats Per Booking
- **Module:** Booking
- **Loại:** Unit
- **Priority:** HIGH
- **Input:** `seatIds` = [s1, s2, s3, s4, s5, s6, s7, s8, s9] (9 ghế)
- **Expected:** `HTTP 422`, errorCode = `ERR_VALIDATION`, message ghi rõ max 8
- **Ref:** BL-001

---

### TC-005 — Payment Webhook Duplicate
- **Module:** Payment
- **Loại:** Integration
- **Priority:** CRITICAL
- **Input:** Gửi 2 lần VNPay webhook với cùng `vnp_TxnRef` và `vnp_TransactionNo`
- **Expected:** Lần 1: booking → CONFIRMED; Lần 2: trả `200 OK` ngay, booking status không đổi, không tạo `payment_events` mới
- **Ref:** BL-010, EC-002

---

### TC-006 — Payment Webhook Arrives After Booking Expired
- **Module:** Payment
- **Loại:** Integration
- **Priority:** HIGH
- **Input:** Booking status = EXPIRED; nhận VNPay webhook success
- **Expected:** Booking status vẫn = EXPIRED; `payment_events` được ghi với note expired; trả `200 OK`
- **Ref:** EC-002, BL-010

---

### TC-007 — Orphan Booking Cleanup by Scheduler
- **Module:** Booking Scheduler
- **Loại:** Integration
- **Priority:** HIGH
- **Input:** Booking ở `PENDING_PAYMENT` với `expires_at` = 16 phút trước
- **Expected:** Scheduler chạy, booking → EXPIRED, Redis seat hold keys bị DEL, screening_seat_status → AVAILABLE
- **Ref:** EC-003, BL-001

---

### TC-008 — Guest Booking Without Auth (Happy Path)
- **Module:** Booking
- **Loại:** Integration
- **Priority:** HIGH
- **Input:** Không có Authorization header; `guestEmail` = "guest@test.com", `guestPhone` = "0901234567"
- **Expected:** `HTTP 201`, booking tạo thành công với `user_id = NULL`, `guest_email` populated
- **Ref:** BL-008, UC-003

---

### TC-009 — Guest Booking Missing Phone
- **Module:** Booking
- **Loại:** Unit (Validator)
- **Priority:** MEDIUM
- **Input:** Guest booking với `guestPhone = null`
- **Expected:** `HTTP 422`, validation error trên field `guestPhone`
- **Ref:** BL-008

---

### TC-010 — Couple Seat Rule (Odd Number)
- **Module:** Booking
- **Loại:** Unit
- **Priority:** HIGH
- **Input:** Chọn 1 ghế loại COUPLE (ghế đôi) mà không chọn ghế đôi theo cặp
- **Expected:** `HTTP 422`, error "Ghế đôi phải chọn theo cặp"
- **Ref:** BL-001

---

## TC-011 đến TC-020: KYB & Cinema Management

### TC-011 — KYB Submit Documents (Happy Path)
- **Module:** KYB
- **Loại:** Integration
- **Priority:** HIGH
- **Input:** Brand Admin upload file CCCD + Giấy phép kinh doanh (PDF < 10MB)
- **Expected:** `HTTP 201`, files uploaded lên Cloudinary, `cinema_verification_documents` record tạo với `status = PENDING`
- **Ref:** BL-002, UC-021

---

### TC-012 — KYB Approve by Super Admin
- **Module:** KYB
- **Loại:** Integration
- **Priority:** HIGH
- **Input:** Super Admin gọi `PATCH /admin/kyb/{docId}/approve`
- **Expected:** `cinema.status` → ACTIVE; RabbitMQ message gửi lên `kyb.notification` queue; email thông báo được sent
- **Ref:** BL-002, UC-031

---

### TC-013 — KYB Reject and Re-submit
- **Module:** KYB
- **Loại:** Integration
- **Priority:** HIGH
- **Input:** Admin reject; Brand Admin gửi lại hồ sơ mới
- **Expected:** Hồ sơ cũ giữ `status = REJECTED`; hồ sơ mới `status = PENDING`; cinema vẫn `PENDING`
- **Ref:** BL-002, EC-004

---

### TC-014 — Invalid KYB State Transition
- **Module:** KYB
- **Loại:** Unit
- **Priority:** MEDIUM
- **Input:** Cố gắng approve cinema đã `status = VERIFIED`
- **Expected:** `HTTP 422`, errorCode = `ERR_KYB_INVALID_STATE`
- **Ref:** BL-002

---

### TC-015 — Deactivate Cinema with Future Screenings
- **Module:** Cinema
- **Loại:** Integration
- **Priority:** HIGH
- **Input:** Brand Admin set cinema → MAINTENANCE khi có 5 screenings tương lai
- **Expected:** Warning response với count screenings bị ảnh hưởng; sau confirm, screenings → CANCELLED
- **Ref:** BL-003, EC-005

---

### TC-016 — Movie Removed After Screenings Exist
- **Module:** Movie
- **Loại:** Integration
- **Priority:** MEDIUM
- **Input:** Admin unpublish movie đang có brand_movies active
- **Expected:** `HTTP 409`, message "Movie has active assignments. Unpublish first."
- **Ref:** EC-006, BL-004

---

### TC-017 — Cinema Manager Creates Screening (Happy Path)
- **Module:** Screening
- **Loại:** Integration
- **Priority:** HIGH
- **Input:** Valid `roomId`, `movieId`, `startTime` không overlap
- **Expected:** `HTTP 201`, screening tạo thành công, `screening_seat_status` rows created
- **Ref:** UC-011, BL-004

---

### TC-018 — Brand Admin Assigns Movie to Cinema not in Brand
- **Module:** Movie Distribution
- **Loại:** Integration
- **Priority:** HIGH
- **Input:** Brand Admin cố assign phim tới cinema của brand khác
- **Expected:** `HTTP 403`, errorCode = `ERR_FORBIDDEN`
- **Ref:** BL-004, UC-033

---

### TC-019 — Room Schedule Overlap
- **Module:** Screening
- **Loại:** Integration
- **Priority:** HIGH
- **Input:** Tạo screening lúc 19:30 trong phòng đang có screening 18:00–20:15
- **Expected:** `HTTP 409`, errorCode = `ERR_ROOM_CONFLICT`, trả về conflictingScreeningId
- **Ref:** EC-010, BL-004

---

### TC-020 — Cinema Manager Cannot Access Other Cinema
- **Module:** RBAC
- **Loại:** Integration
- **Priority:** CRITICAL
- **Input:** Cinema Manager A gọi `GET /cinemas/{cinemaB_id}/rooms`
- **Expected:** `HTTP 403`, blocked by RBAC check
- **Ref:** UC-011

---

## TC-021 đến TC-030: Auth & RBAC

### TC-021 — Login with Valid Credentials
- **Module:** Auth
- **Loại:** Integration
- **Priority:** CRITICAL
- **Input:** Valid email + password
- **Expected:** `HTTP 200`, trả về `accessToken` (JWT HS256) và `refreshToken`
- **Ref:** UC-043

---

### TC-022 — Login with Wrong Password
- **Module:** Auth
- **Loại:** Integration
- **Priority:** HIGH
- **Input:** Đúng email, sai password
- **Expected:** `HTTP 401`, errorCode = `ERR_UNAUTHORIZED`
- **Ref:** UC-043

---

### TC-023 — Access Protected Endpoint Without Token
- **Module:** Auth
- **Loại:** Integration
- **Priority:** CRITICAL
- **Input:** Gọi `GET /bookings` không có Authorization header
- **Expected:** `HTTP 401`
- **Ref:** -

---

### TC-024 — Access Admin Endpoint with MEMBER Role
- **Module:** RBAC
- **Loại:** Integration
- **Priority:** CRITICAL
- **Input:** Member token gọi `POST /admin/movies`
- **Expected:** `HTTP 403`, errorCode = `ERR_FORBIDDEN`
- **Ref:** -

---

### TC-025 — Token Blacklist after Logout
- **Module:** Auth
- **Loại:** Integration
- **Priority:** HIGH
- **Input:** Logout → sử dụng lại token cũ
- **Expected:** `HTTP 401`, token bị blacklist trong Redis
- **Ref:** -

---

### TC-026 — Refresh Token Flow
- **Module:** Auth
- **Loại:** Integration
- **Priority:** HIGH
- **Input:** Expired access token + valid refresh token
- **Expected:** `HTTP 200`, new access token issued
- **Ref:** -

---

### TC-027 — Brand Admin Cannot Access Another Brand
- **Module:** RBAC
- **Loại:** Integration
- **Priority:** CRITICAL
- **Input:** Brand Admin A gọi `GET /brands/{brandB_id}`
- **Expected:** `HTTP 403`
- **Ref:** -

---

## TC-028 đến TC-040: Không sử dụng (reserved cho V2)

---

## TC-031 đến TC-040: Loyalty & Vouchers

### TC-031 — Accrue Points After CONFIRMED Booking
- **Module:** Loyalty
- **Loại:** Integration
- **Priority:** HIGH
- **Input:** Booking final_amount = 250,000đ, member user
- **Expected:** `loyalty_accounts.balance` tăng thêm 25 điểm (`floor(250000/10000)`)
- **Ref:** BL-007

---

### TC-032 — No Points for Guest Booking
- **Module:** Loyalty
- **Loại:** Unit
- **Priority:** HIGH
- **Input:** Booking với `user_id = NULL` (guest) được CONFIRMED
- **Expected:** Không tạo `loyalty_transactions`, không cộng điểm
- **Ref:** BL-007, BL-008

---

### TC-033 — Redeem Points for Voucher (Happy Path)
- **Module:** Loyalty
- **Loại:** Integration
- **Priority:** HIGH
- **Input:** Member có 100 điểm, gọi `POST /loyalty/redeem` với 100 điểm
- **Expected:** `loyalty_accounts.balance` trừ 100; voucher tạo với `discount_fixed = 10000`; 30-day expiry
- **Ref:** BL-007

---

### TC-034 — Insufficient Points for Redemption
- **Module:** Loyalty
- **Loại:** Unit
- **Priority:** MEDIUM
- **Input:** Member có 80 điểm, try redeem 100 điểm
- **Expected:** `HTTP 422`, errorCode = `ERR_INSUFFICIENT_POINTS`, `{currentPoints: 80, required: 100}`
- **Ref:** BL-007, EC-007

---

### TC-035 — Concurrent Voucher Lock
- **Module:** Loyalty / Voucher
- **Loại:** Integration
- **Priority:** HIGH
- **Input:** 2 concurrent requests áp dụng cùng voucher vào 2 bookings
- **Expected:** 1 request thành công (voucher LOCKED), 1 request trả `HTTP 409 ERR_VOUCHER_INVALID`
- **Ref:** BL-006, EC-008

---

### TC-036 — Voucher Unlock on Booking Fail
- **Module:** Loyalty / Voucher
- **Loại:** Integration
- **Priority:** HIGH
- **Input:** Booking với voucher LOCKED → payment fail → booking EXPIRED
- **Expected:** `voucher.status` quay lại ACTIVE
- **Ref:** BL-006, EC-008

---

### TC-037 — Voucher Expired Cannot Be Applied
- **Module:** Voucher
- **Loại:** Unit
- **Priority:** MEDIUM
- **Input:** Voucher với `expires_at` = 2 ngày trước
- **Expected:** `HTTP 422`, errorCode = `ERR_VOUCHER_EXPIRED`
- **Ref:** BL-006

---

### TC-038 — Discount Stacking (Event + Voucher)
- **Module:** Booking / Pricing
- **Loại:** Unit
- **Priority:** HIGH
- **Input:** base_price = 100,000; event_discount = 10%; voucher = 20,000 fixed
- **Expected:** `final_amount = 100,000 × 0.9 - 20,000 = 70,000` ≥ 0
- **Ref:** BL-005, BL-006

---

### TC-039 — Final Amount Never Negative
- **Module:** Booking / Pricing
- **Loại:** Unit
- **Priority:** HIGH
- **Input:** base_price = 20,000; event_discount = 50%; voucher = 30,000 fixed
- **Expected:** `final_amount = MAX(0, 10,000 - 30,000) = 0`
- **Ref:** BL-005, BL-006

---

## TC-040 đến TC-050: Edge Cases & RBAC Combinations

### TC-041 — Guest Email Matches Member Account
- **Module:** Booking
- **Loại:** Integration
- **Priority:** MEDIUM
- **Input:** Member account exists for `mintri@gmail.com`; Guest booking với email = `mintri@gmail.com`
- **Expected:** Booking tạo thành công như guest; `user_id = NULL`; email gửi bình thường; không lộ "email đã có tài khoản"
- **Ref:** BL-008, EC-009

---

### TC-042 — Super Admin Accesses Any Resource
- **Module:** RBAC
- **Loại:** Integration
- **Priority:** HIGH
- **Input:** Super Admin token gọi `GET /brands/{anyId}/cinemas`
- **Expected:** `HTTP 200`, không bị 403
- **Ref:** -

---

### TC-043 — HMAC Webhook Verification Failure
- **Module:** Payment
- **Loại:** Unit
- **Priority:** CRITICAL
- **Input:** VNPay webhook với hash sai hoặc bị tamper
- **Expected:** `HTTP 400`, request bị reject, không xử lý payment
- **Ref:** BL-010

---

### TC-044 — Movie Search with Redis Cache Hit
- **Module:** Movie
- **Loại:** Integration
- **Priority:** MEDIUM
- **Input:** Gọi `GET /movies` 2 lần liên tiếp
- **Expected:** Lần 1: DB query; Lần 2: cache hit (Redis), không query DB
- **Ref:** architecture.md (Redis cache)

---

### TC-045 — Screening Seat Map Includes Hold Status
- **Module:** Screening
- **Loại:** Integration
- **Priority:** HIGH
- **Input:** `GET /screenings/{id}/seat-map`; ghế E5 đang HELD trong Redis
- **Expected:** Response seat map bao gồm E5 với `status = HELD`
- **Ref:** UC-001

---

### TC-046 — Create Screening with Movie Not Assigned to Cinema
- **Module:** Screening
- **Loại:** Integration
- **Priority:** HIGH
- **Input:** Cinema Manager tạo screening với `movieId` chưa được assign cho cinema đó
- **Expected:** `HTTP 422`, movie chưa được assign
- **Ref:** BL-004

---

### TC-047 — Large File KYB Upload Rejection
- **Module:** KYB
- **Loại:** Integration
- **Priority:** MEDIUM
- **Input:** Upload file > 10MB
- **Expected:** `HTTP 413` hoặc `HTTP 422` với message file size exceeded
- **Ref:** UC-021

---

### TC-048 — Expired Session Token Refresh
- **Module:** Auth
- **Loại:** Integration
- **Priority:** MEDIUM
- **Input:** Refresh token đã hết hạn (> 30 ngày)
- **Expected:** `HTTP 401`, user phải login lại
- **Ref:** -

---

### TC-049 — Create Room with Duplicate Name in Same Cinema
- **Module:** Room
- **Loại:** Integration
- **Priority:** LOW
- **Input:** Tạo room với `name = "Phòng 1"` trong cinema đã có "Phòng 1"
- **Expected:** `HTTP 409` hoặc `HTTP 422`
- **Ref:** -

---

### TC-050 — Full Booking Flow E2E (Regression)
- **Module:** All
- **Loại:** E2E (Cypress)
- **Priority:** CRITICAL
- **Input:** Guest user → chọn phim → chọn suất → chọn ghế → nhập thông tin → VNPay sandbox → trả về success
- **Expected:** Booking `CONFIRMED`, email QR gửi đến địa chỉ guest
- **Ref:** UC-001, UC-003, SD-01

---

## Bảng tổng hợp

| Range | Module | Test count | Priority |
|---|---|---|---|
| TC-001–010 | Booking & Seat Hold | 10 | CRITICAL/HIGH |
| TC-011–020 | KYB & Cinema | 10 | HIGH |
| TC-021–027 | Auth & RBAC | 7 | CRITICAL/HIGH |
| TC-031–039 | Loyalty & Vouchers | 9 | HIGH |
| TC-041–050 | Edge Cases & E2E | 10 | CRITICAL~LOW |
| **Total** | | **46** | |
