# Task Breakdown — OMoTickBS V1

> Tất cả task cho V1. Format: `BE-{n}` (Backend) / `FE-{n}` (Frontend).

> Priority: P0 = blocking, P1 = important, P2 = nice-to-have V1.

---

## Phase 0: Project Setup

| ID | Task | Type | Priority | Dependency |
|---|---|---|---|---|
| BE-001 | Khởi tạo Spring Boot project (Java 21, Maven) | BE | P0 | - |
| BE-002 | Cấu hình PostgreSQL + Flyway | BE | P0 | BE-001 |
| BE-003 | Cấu hình Redis + RedisTemplate | BE | P0 | BE-001 |
| BE-004 | Cấu hình RabbitMQ exchanges + queues | BE | P0 | BE-001 |
| BE-005 | Setup Cloudinary SDK | BE | P0 | BE-001 |
| BE-006 | Setup Resend email client | BE | P0 | BE-001 |
| BE-007 | Cấu hình SpringDoc OpenAPI (Swagger UI) | BE | P1 | BE-001 |
| BE-008 | Docker Compose dev (Postgres, Redis, RabbitMQ) | BE | P0 | - |
| BE-009 | GitHub Actions PR Gate pipeline | DevOps | P0 | - |
| BE-010 | GitHub Actions Deploy to Staging pipeline | DevOps | P1 | BE-009 |
| FE-001 | Khởi tạo Vite + React 18 + TypeScript project | FE | P0 | - |
| FE-002 | Setup Tailwind CSS + Ant Design v5 | FE | P0 | FE-001 |
| FE-003 | Setup TanStack Query v5 + Axios | FE | P0 | FE-001 |
| FE-004 | Setup Zustand stores structure | FE | P0 | FE-001 |
| FE-005 | Setup Zod + React Hook Form | FE | P1 | FE-001 |
| FE-006 | Setup Vitest + React Testing Library | FE | P1 | FE-001 |

---

## Phase 1: Auth & RBAC

| ID | Task | UC/BL Ref | Priority | Dependency |
|---|---|---|---|---|
| BE-011 | Flyway V1: RBAC tables (roles, permissions, user_roles) | - | P0 | BE-002 |
| BE-012 | Flyway V2: users table + user_role_scopes table + DataSeeder (CommandLineRunner, SETUP_ADMIN_EMAIL/PASSWORD) | - | P0 | BE-011 |
| BE-013 | Implement JWT HS256 (HMAC secret) + JwtUtil| - | P0 | BE-001 |
| BE-014 | JwtAuthFilter (request filter) | - | P0 | BE-013 |
| BE-015 | POST /auth/register — Member registration | UC-041 | P0 | BE-014 |
| BE-016 | POST /auth/login — Login + issue tokens | UC-042 | P0 | BE-014 |
| BE-017 | POST /auth/logout — Redis blacklist | - | P0 | BE-013 |
| BE-018 | POST /auth/refresh — Refresh token | - | P0 | BE-013 |
| BE-019 | RBAC @RequiresPermission annotation + AOP | - | P0 | BE-014 |
| BE-020 | GlobalExceptionHandler + ApiResponse wrapper | - | P0 | BE-001 |
| FE-011 | Login page + form validation | - | P0 | FE-005 |
| FE-012 | Register page + form validation | - | P0 | FE-005 |
| FE-013 | Auth store (Zustand) + axios interceptor (token attach + refresh) | - | P0 | FE-003, FE-004 |
| FE-014 | Protected route component | - | P0 | FE-013 |
| FE-015 | Role-based navigation rendering | - | P1 | FE-013 |

---

## Phase 2: Brand Onboarding + Cinema Management

### 2A — Brand Registration & KYB Review (UC-020, UC-035)

| ID | Task | UC/BL Ref | Priority | Dependency |
|---|---|---|---|---|
| BE-023 | `GET /brands/{id}` + `PATCH /brands/{id}` — Manage brand info | - | P0 | BE-022 |
| BE-024 | `GET /admin/brands` + `GET /admin/brands/{id}` — Brand review queue (paginated, filter by status) | UC-035 | P0 | BE-021 |
| BE-025 | `PATCH /admin/brands/{id}/approve` — Grant BRAND_ADMIN scope, INSERT `user_role_scopes`, notify via RabbitMQ | UC-035 | P0 | BE-004, BE-024 |
| BE-026 | `PATCH /admin/brands/{id}/reject` — Từ chối hồ sơ, notify + ghi `status_action_logs` | UC-035 | P0 | BE-004, BE-024 |

### 2B — Cinema Branch Management & KYB (UC-023, UC-032, UC-027)

| ID | Task | UC/BL Ref | Priority | Dependency |
|---|---|---|---|---|
| BE-027 | `POST /brands/{id}/cinemas` — Tạo cinema branch + upload KYB docs (multipart/form-data → Cloudinary) | UC-023 | P0 | BE-005, BE-022 |
| BE-028 | `GET /brands/{id}/cinemas` + `GET /cinemas/{id}` + `PATCH /cinemas/{id}` | - | P0 | BE-027 |
| BE-029 | KYB Review: `GET /admin/kyb` (queue) + `GET /admin/kyb/{documentId}` (detail + media URLs) | UC-032 | P0 | BE-027 |
| BE-030 | `PATCH /admin/kyb/{documentId}/approve` → Cinema ACTIVE (chỉ duyệt toàn phần) + `PATCH /admin/kyb/{documentId}/reject` | UC-032 | P0 | BE-004, BE-029 |
| BE-031 | `GET /brands/{id}/kyb` — Brand Admin xem trạng thái KYB cinema của mình | - | P0 | BE-030 |
| BE-032 | Brand + Cinema KYB Notification Consumers (RabbitMQ → Resend): brand approve/reject + cinema KYB outcomes | - | P0 | BE-006 |

### 2C — Ticket Staff Management (UC-045)

| ID | Task | UC/BL Ref | Priority | Dependency |
|---|---|---|---|---|
| BE-034 | `POST /cinemas/{id}/staff` — Brand Admin (hoặc Cinema Manager nếu `allow_manager_create_staff = true`) tạo tài khoản TICKET_STAFF + INSERT `user_role_scopes` scoped to cinema | UC-045 | P0 | BE-019, BE-027 |
| BE-035 | `GET /cinemas/{id}/staff` + `DELETE /cinemas/{id}/staff/{userId}` — Danh sách + thu hồi quyền Ticket Staff | UC-045 | P0 | BE-034 |
| FE-021 | Brand Admin + Cinema Manager dashboard layout (sidebar, nav, role-based menu items) | - | P0 | FE-014 |
| FE-022 | Multi-step Brand Onboarding form (5 bước, onBlur name check, draft recovery, file upload preview) | UC-020 | P0 | FE-005 |
| FE-023 | Brand onboarding status page + Super Admin brand review screen (danh sách, chi tiết, approve/reject) | UC-020, UC-035 | P0 | FE-014 |
| FE-024 | Cinema branch creation form + KYB document upload | UC-023 | P0 | FE-014 |
| FE-025 | Super Admin cinema KYB review screen — nút "Duyệt toàn phần" và "Từ chối" | UC-032 | P0 | FE-014 |
| FE-026 | Brand Admin KYB status dashboard — hiển thị trạng thái PENDING/ACTIVE/REJECTED | - | P0 | FE-014 |
| FE-027 | Cinema Manager: Ticket Staff management UI (danh sách, thêm mới, thu hồi) | UC-045 | P0 | FE-021 |

---

## Phase 3: Movie Catalog & Distribution

| ID | Task | UC/BL Ref | Priority | Dependency |
|---|---|---|---|---|
| BE-041 | Flyway V4: `movies` + `genres` + `movie_genres` + `brand_movies` + `cinema_movies` (với metadata: `cinema_movie_assignment_status_enum`, `start_date`, `end_date`, `min_showtimes_per_day`, `assignment_status`, `note`) | - | P0 | BE-021 |
| BE-042 | Admin movie CRUD: `POST /admin/movies` + `PATCH /admin/movies/{id}` + status toggle (PUBLISHED/DRAFT/ARCHIVED) | UC-031 | P0 | BE-041 |
| BE-043 | `POST /admin/movies/{id}/push-to-brands` — Distribute phim xuống toàn bộ brand | BL-004 | P0 | BE-042 |
| BE-044 | `POST /brands/{id}/movies/{movieId}/pull` — Brand kéo phim vào danh mục | BL-004 | P0 | BE-043 |
| BE-045 | `POST /brands/{id}/cinemas/{cinemaId}/movies/{movieId}` — Phân bổ phim kèm UC-022 metadata: `startDate`, `endDate`, `minShowtimesPerDay`, `note`; `DELETE` để thu hồi phân bổ | UC-022, BL-004 | P0 | BE-044 |
| BE-046 | `GET /movies` — Public movie list (Redis cache 5 min) + `GET /movies/{id}` — movie detail | - | P0 | BE-003, BE-041 |
| BE-047 | `GET /brands/{id}/movies` — Brand Admin movie library + `GET /brands/{id}/cinemas/{cinemaId}/movies` — Cinema Manager assigned movies (kèm assignment_status) | - | P0 | BE-044 |
| FE-041 | Admin: Movie management UI (create, edit, publish/unpublish, distribute) | UC-031 | P0 | FE-014 |
| FE-042 | Brand Admin: Movie library page — pull phim, assign to cinema với form nhập `startDate`, `endDate`, `minShowtimesPerDay` | UC-022 | P0 | FE-021 |
| FE-043 | Cinema Manager: Assigned movies list — filter by `assignment_status`, xem chỉ tiêu lịch chiếu | UC-022 | P0 | FE-021 |
| FE-044 | Public: Movie catalog page (grid, search, filter by genre/province) | - | P0 | FE-003 |
| FE-045 | Public: Movie detail page (poster, thông tin, danh sách suất chiếu) | - | P0 | FE-044 |

---

## Phase 4: Rooms, Screenings & Brand Config

### 4A — Rooms, Seat Types, Seats (UC-012)

| ID | Task | UC/BL Ref | Priority | Dependency |
|---|---|---|---|---|
| BE-051 | Flyway V5: `rooms` + `seat_types` + `seats` + `brand_configs` (13 params, DEFAULT values) | - | P0 | BE-021 |
| BE-052 | CRUD `GET/POST /cinemas/{id}/rooms` + `GET/PATCH/DELETE /cinemas/{id}/rooms/{roomId}` | UC-012 | P0 | BE-051 |
| BE-053 | CRUD `GET/POST /cinemas/{id}/seat-types` + `PATCH /cinemas/{id}/seat-types/{id}` | UC-012 | P0 | BE-051 |
| BE-054 | `PUT /cinemas/{id}/rooms/{roomId}/seats` — Bulk upsert seat map | UC-012 | P0 | BE-053 |

### 4B — Screenings (UC-011)

| ID | Task | UC/BL Ref | Priority | Dependency |
|---|---|---|---|---|
| BE-055 | Flyway V6: `screenings` + `screening_seat_status` | - | P0 | BE-041, BE-051 |
| BE-056 | `POST /cinemas/{id}/screenings` — Tạo suất chiếu (DB EXCLUDE overlap check + CLEANING_BUFFER_TIME từ brand config) | UC-011, BL-004, EC-010 | P0 | BE-055 |
| BE-057 | `GET /cinemas/{id}/screenings` (Cinema Manager lịch chiếu) + `GET /screenings/{id}` (public detail) | UC-001 | P0 | BE-056 |
| BE-058 | `GET /screenings/{id}/seats` — Sơ đồ ghế real-time (screening_seat_status + Redis hold overlay) | BL-001 | P0 | BE-003, BE-055 |

### 4C — Brand Config (UC-028)

| ID | Task | UC/BL Ref | Priority | Dependency |
|---|---|---|---|---|
| BE-059 | `BrandConfigService`: `getConfig(brandId)` — merge defaults nếu chưa có bản ghi; `updateConfig()` — save + invalidate Redis cache + set `effective_from = CURRENT_DATE + 1` | UC-028 | P0 | BE-003, BE-051 |
| BE-060 | `GET /brands/{id}/config` + `PUT /brands/{id}/config` | UC-028 | P0 | BE-059 |
| FE-051 | Cinema Manager: Room + Seat Type management UI | UC-012 | P0 | FE-027 |
| FE-052 | Cinema Manager: Seat map designer (bulk upsert, colour-code by seat type) | UC-012 | P0 | FE-051 |
| FE-053 | Cinema Manager: Screening calendar + create screening form (với overlap warning, cleaning buffer info) | UC-011 | P0 | FE-043, FE-051 |
| FE-054 | Public: Date/time screening picker (grouped by date) | UC-001 | P0 | FE-045 |
| FE-055 | Public: Seat map component (real-time status, colour by type/status, max seats từ brand config) | UC-001, BL-001 | P0 | FE-054 |
| FE-056 | Brand Admin: Brand Config settings page (13 params, effective date notice, help tooltips) | UC-028 | P0 | FE-021 |

---

## Phase 5: Booking Core

### 5A — Seat Hold & Booking (UC-001, UC-003, BL-001, EC-001, EC-013)

| ID | Task | UC/BL Ref | Priority | Dependency |
|---|---|---|---|---|
| BE-061 | Flyway V7: `bookings` (`booking_status_enum` gồm `CHECKED_IN`, `checked_in_by UUID`, `checked_in_at`) + `booking_items` | - | P0 | BE-055 |
| BE-062 | `SeatHoldService` — Redis SETNX atomic hold (TTL từ `brand_configs.seat_hold_ttl_seconds`), rollback nếu partial fail | BL-001, EC-001 | P0 | BE-003, BE-059 |
| BE-063 | `SeatBlockingRuleValidator` — validate BLOCK_SINGLE_SEAT_IN_MIDDLE / BLOCK_SINGLE_SEAT_AT_EDGE; check exemptions (`ignoreBlockWhenOccupancyLessThan`, `ignoreRuleBeforeShowtimeMinutes`, `seatTypeRowExempt`) từ brand config | BL-011, EC-013 | P0 | BE-059, BE-062 |
| BE-064 | `POST /bookings/hold` — Tạo seat hold: gọi `SeatBlockingRuleValidator` trước → 422 `ERR_SEAT_RULE_VIOLATION` với `violatingSeatIds[]` nếu vi phạm; success → INSERT booking `PENDING_PAYMENT` | UC-001, EC-013 | P0 | BE-062, BE-063 |
| BE-065 | `POST /bookings/{id}/guest-info` — Capture thông tin khách vãng lai | UC-003 | P0 | BE-064 |
| BE-066 | `GET /bookings/{id}` — Booking detail + `GET /users/me/bookings` — Member lịch sử đặt vé | UC-007 | P0 | BE-064 |
| BE-067 | `BookingExpiryScheduler` (@Scheduled) — Expire orphan bookings (PENDING_PAYMENT quá TTL, không có webhook) | EC-003 | P0 | BE-064 |
| BE-068 | `SeatReleaseConsumer` (RabbitMQ) — Giải phóng Redis hold khi booking EXPIRED | BL-001 | P0 | BE-004 |

### 5B — Guest Access Token & OTP History (UC-006, EC-014)

| ID | Task | UC/BL Ref | Priority | Dependency |
|---|---|---|---|---|
| BE-069 | `GuestAccessTokenService` — Issue short-lived JWT (15 min), lưu Redis `guest_token:{email}`, gửi link qua email | UC-006 | P0 | BE-003, BE-006 |
| BE-070 | `POST /auth/guest-otp` — Tạo OTP 6 số, lưu Redis `otp:{email}` TTL 5 min, gửi email; block sau 5 lần sai (Redis counter) | EC-014 | P0 | BE-003, BE-006 |
| BE-071 | `POST /auth/guest-otp/verify` — Verify OTP → trả guest session token (short-lived JWT) | EC-014 | P0 | BE-070 |
| BE-072 | `GET /bookings/guest-history` — Lấy danh sách booking by guest email (từ guestToken header) | UC-006 | P0 | BE-071 |
| BE-073 | `POST /bookings/{id}/resend-ticket` — Gửi lại email vé (rate-limited, re-queue TicketWorker) | UC-044 | P0 | BE-004, BE-006 |
| FE-061 | Booking summary page (ghế đã chọn, pricing, countdown timer TTL từ brand config) | - | P0 | FE-055 |
| FE-062 | Seat blocking error UI — highlight ghế vi phạm màu cam (⚠), inline error message `ERR_SEAT_RULE_VIOLATION` | EC-013 | P0 | FE-055 |
| FE-063 | Guest checkout form (email + phone, validation) | UC-003, BL-008 | P0 | FE-061 |
| FE-064 | Member booking history page | UC-007 | P1 | FE-014 |
| FE-065 | Guest ticket lookup page — form nhập email → gọi OTP → hiển thị danh sách booking | UC-006, EC-014 | P0 | FE-003 |
| FE-066 | OTP input component (6 ô digit, countdown 60s "Gửi lại", max 5 lần sai → khóa) | EC-014 | P0 | FE-065 |

---

## Phase 6: Payment

| ID | Task | UC/BL Ref | Priority | Dependency |
|---|---|---|---|---|
| BE-074 | Flyway V8: `payment_transactions` + `payment_events` + `audit_alert_logs` (`alert_type`, `booking_id`, `gateway_transaction_id`, `resolved`) | - | P0 | BE-061 |
| BE-075 | `POST /payments/initiate` — Tạo payment URL (VNPay/MoMo/ZaloPay), INSERT payment_transaction | - | P0 | BE-074 |
| BE-076 | `GET /payments/{transactionId}/status` — Trạng thái giao dịch | - | P0 | BE-075 |
| BE-077 | Webhook handlers: `POST /payments/webhook/vnpay` + `/momo` + `/zalopay` — HMAC verify + idempotency check (`gateway_transaction_id`) → publish to BookingConfirmQueue | BL-010, EC-002 | P0 | BE-075 |
| BE-078 | `BookingConfirmConsumer` (RabbitMQ): Happy path → CONFIRMED + seat BOOKED + queue TicketWorker + accrue loyalty. **Late webhook (WEBHOOK_AFTER_TTL)**: vẫn CONFIRMED + restore seat BOOKED + INSERT `audit_alert_logs` (type=WEBHOOK_AFTER_TTL, resolved=false) + gửi email | BL-010, EC-002 | P0 | BE-004, BE-006, BE-074 |
| BE-079 | `GET /admin/audit-alerts?resolved=false` + `PATCH /admin/audit-alerts/{id}/resolve` — Super Admin xem và resolve webhook alerts | - | P1 | BE-078 |
| FE-071 | Payment method selector (VNPay / MoMo / ZaloPay, logo + radio) | - | P0 | FE-061 |
| FE-072 | Payment redirect flow (initiate → redirect sang gateway → return URL handler) | - | P0 | FE-071 |
| FE-073 | Payment success/failure page (polling `GET /payments/{id}/status` sau redirect) | - | P0 | FE-072 |
| FE-074 | Super Admin: Audit Alerts panel — bảng WEBHOOK_AFTER_TTL alerts, nút "Resolve", filter by date | - | P1 | FE-014 |

---

## Phase 7: Check-in & Ticket Staff *(Phase mới)*

| ID | Task | UC/BL Ref | Priority | Dependency |
|---|---|---|---|---|
| BE-080 | TICKET_STAFF JWT scoping — `JwtUtil` xác định scope cinema; `@RequiresRole(TICKET_STAFF)` + cinema scope guard | UC-044 | P0 | BE-019, BE-034 |
| BE-081 | `GET /bookings/check-in/lookup?qr=...&bookingId=...` — Tra cứu vé (STAFF): trả booking detail + guestName + seatLabels[] + status | UC-044 | P0 | BE-080 |
| BE-082 | `POST /bookings/{id}/check-in` — Check-in vé (STAFF): validate CONFIRMED status, đúng cinema scope (`ERR_WRONG_CINEMA`), showtime chưa kết thúc (`ERR_SHOWTIME_ENDED`), chưa CHECKED_IN (`ERR_ALREADY_CHECKED_IN` 409). Success: UPDATE CHECKED_IN + checked_in_by + checked_in_at → gửi lệnh in → trả `{checkInSuccess, printStatus}` | UC-044, EC-015, EC-016 | P0 | BE-080, BE-082 |
| BE-083 | `POST /bookings/{id}/reprint` — Gửi lại lệnh in (STAFF), idempotent, chỉ cho phép nếu status=CHECKED_IN, không thay đổi trạng thái | EC-016 | P0 | BE-082 |
| BE-084 | `PrinterService` adapter — gửi lệnh in qua TCP/IP (pluggable, cấu hình printer IP per cinema) | UC-044 | P0 | BE-082 |
| FE-075 | Staff Web: Login page dành riêng cho TICKET_STAFF | UC-044 | P0 | FE-013 |
| FE-076 | Staff Web: QR scanner UI (webcam) + manual booking ID input fallback | UC-044 | P0 | FE-075 |
| FE-077 | Staff Web: Booking detail confirmation screen (tên khách, ghế, phim, suất chiếu, status badge) | UC-044 | P0 | FE-076 |
| FE-078 | Staff Web: Check-in success screen — badge "✓ Đã check-in" + print status indicator | EC-016 | P0 | FE-077 |
| FE-079 | Staff Web: Printer error handling — warning "Lỗi in vé" + nút "In lại" (`POST /reprint`) | EC-016 | P0 | FE-078 |
| FE-080 | Staff Web: Anti-fraud alert modal — cảnh báo đỏ `ERR_ALREADY_CHECKED_IN` với `checkedInAt` + `checkedInBy` (tên nhân viên) | EC-015 | P0 | FE-077 |

---

## Phase 8: Loyalty & Events / Promotions

### 8A — Loyalty System (BL-007, UC-008)

| ID | Task | UC/BL Ref | Priority | Dependency |
|---|---|---|---|---|
| BE-085 | Flyway V9: `loyalty_accounts` + `loyalty_transactions` + `vouchers` | - | P1 | BE-074 |
| BE-086 | `LoyaltyService.accruePoints()` — gọi từ `BookingConfirmConsumer` sau CONFIRMED | BL-007 | P1 | BE-085 |
| BE-087 | `GET /loyalty/balance` + `GET /loyalty/transactions` — Số dư điểm + lịch sử | - | P1 | BE-086 |
| BE-088 | `POST /loyalty/redeem` — Đổi điểm lấy voucher; `GET /loyalty/vouchers` — danh sách voucher còn hiệu lực | BL-007 | P1 | BE-086 |
| BE-089 | Voucher validation + lock/unlock trong `BookingService` (SELECT FOR UPDATE — EC-008 concurrent use guard) | BL-006, EC-008 | P1 | BE-085 |

### 8B — Events / Promotions (UC-014, US-042, US-054)

| ID | Task | UC/BL Ref | Priority | Dependency |
|---|---|---|---|---|
| BE-090 | Flyway V10: `cinema_events` (đầy đủ schema: `event_status_enum`, `event_scope_enum`, `brand_id`, `proposal_reason`, `review_reason`, `reviewed_by`) | - | P1 | BE-055 |
| BE-091 | Cinema Manager: `POST /cinemas/{id}/events` — Tạo đề xuất khuyến mãi; đọc `auto_approve_promotion` từ brand config Redis cache: status = APPROVED nếu true, PENDING nếu false | UC-014, US-042 | P1 | BE-090, BE-059 |
| BE-092 | Brand Admin: `GET /brands/{id}/events?status=PENDING` + `PATCH /brands/{id}/events/{id}/approve` + `PATCH /brands/{id}/events/{id}/reject` (body: `{reason}`) | US-042 | P1 | BE-091 |
| BE-093 | Brand Admin: `POST /brands/{id}/events` — Tạo sự kiện cấp Brand (scope=BRAND, status=APPROVED auto) | US-054 | P1 | BE-090 |
| BE-094 | Pricing engine: event discount (PERCENTAGE/FIXED_AMOUNT + `max_discount_cap`) + voucher stacking formula | BL-005, BL-006 | P1 | BE-089, BE-090 |
| FE-081 | Brand Admin: Event approval queue — danh sách PENDING, modal xem chi tiết, nút Duyệt/Từ chối + reason | US-042 | P1 | FE-021 |
| FE-082 | Cinema Manager: Event proposal form + status tracking (PENDING/APPROVED/REJECTED badge + review_reason) | UC-014 | P1 | FE-021 |
| FE-083 | Brand Admin: Brand-level event creation form (scope=BRAND, áp dụng toàn chuỗi) | US-054 | P1 | FE-021 |
| FE-084 | Member: Voucher apply at checkout — input code, hiển thị discount amount | BL-006 | P1 | FE-063 |
| FE-085 | Member: Points redemption page + loyalty widget (balance, earn/spend history) | BL-007 | P1 | FE-064 |

---

## Phase 9: QA & Launch Prep

| ID | Task | Priority | Owner |
|---|---|---|---|
| QA-001 | Cypress E2E: Full guest booking flow (chọn ghế → seat blocking error → re-select → payment → QR email → guest history link) | P0 | QA |
| QA-002 | Cypress E2E: Guest Access Token expiry → OTP flow → booking history (EC-014) | P0 | QA |
| QA-003 | Cypress E2E: Member booking + voucher apply + loyalty accrual | P0 | QA |
| QA-004 | Cypress E2E: Brand onboarding (UC-020) + brand approve (UC-035) + cinema KYB duyệt toàn phần (PENDING → ACTIVE/REJECTED) | P0 | QA |
| QA-005 | Cypress E2E: Check-in happy path (QR scan → CHECKED_IN → print OK) | P0 | QA |
| QA-006 | Cypress E2E: Check-in edge cases — duplicate check-in (EC-015: 409 alert), printer failure (EC-016: reprint flow) | P0 | QA |
| QA-007 | OWASP ZAP security scan trên Staging | P0 | Dev |
| QA-008 | JWT tampering + RBAC matrix test (5 roles × key endpoints: PUBLIC/MEMBER/CINEMA/BRAND/ADMIN/STAFF) | P0 | Dev |
| QA-009 | Load test: 100 concurrent bookings (k6) — seat hold race condition + seat blocking rule load | P1 | Dev |
| QA-010 | Payment sandbox E2E (VNPay + MoMo + ZaloPay) + late webhook simulation (WEBHOOK_AFTER_TTL → audit_alert_logs) | P0 | Dev |
| QA-011 | Manual QA sign-off — tất cả P0 features | P0 | Lead |
| QA-012 | Setup GitHub Production environment với manual approval gate | P0 | DevOps |
| QA-013 | Production secrets rotation + injection (DB, Redis, JWT secret, payment keys, Cloudinary, Resend) | P0 | DevOps |

---

## Dependency Graph Summary

```
Phase 0 (Setup)
    ↓
Phase 1 (Auth & RBAC)
    ↓
Phase 2 (Brand Onboarding + Cinema + KYB duyệt toàn phần + Ticket Staff)
    ↓
Phase 3 (Movies + Distribution + cinema_movies metadata)
    ↓
Phase 4 (Rooms + Screenings + Brand Config)
    ↓
Phase 5 (Booking Core + Seat Blocking Rules + Guest Access Token)
    ↓
Phase 6 (Payment + Webhook Source-of-Truth + audit_alert_logs)
    ↓              ↓
Phase 7            Phase 8
(Check-in &        (Loyalty &
Ticket Staff)      Events/Promotions)
    ↓              ↓
Phase 9 (QA & Launch Prep)
```

**Flyway migration order:** V3 (Phase 2) → V4 (Phase 3) → V5–V6 (Phase 4) → V7 (Phase 5) → V8 (Phase 6) → V9–V10 (Phase 8)

**Frontend** chạy song song từ Phase 1 trở đi — cần Backend APIs ổn định (hoặc dùng MSW mock).

**Phase 7 & 8 có thể chạy song song** — cả hai đều phụ thuộc Phase 6 hoàn thành nhưng không phụ thuộc nhau.
