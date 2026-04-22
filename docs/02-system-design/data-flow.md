# Data Flow Diagrams — OMoTickBS

> Mô tả luồng dữ liệu qua các thành phần hệ thống cho 5 critical flows. Ký hiệu: `[Component]` = thành phần xử lý, `(Data)` = dữ liệu, `→` = hướng đi.

---

## Flow A: Ticket Booking (Đặt Vé) — Critical Path

### A.1 Luồng chọn ghế và giữ chỗ (Seat Hold)

```
[Browser / Client]
    │
    │ (1) GET /api/v1/screenings/{id}/seats
    ▼
[API Server — ScreeningController]
    │
    │ (2) Query screening_seat_status
    ▼
[Redis]  ←──── Cache: key = "screening:seats:{id}"
    │           TTL = 30 giây
    │ (3) Nếu cache miss → query PostgreSQL
    ▼
[PostgreSQL — screening_seat_status]
    │
    │ (4) Return: seat_id, row, col, seat_type, status (AVAILABLE/HELD/BOOKED), price
    ▼
[API Server] ──► (5) Merge: ghế HELD thêm vào từ Redis pattern "seat:hold:{screeningId}:*"
    │
    │ (6) Response: Seat Map JSON
    ▼
[Browser] ──► Render sơ đồ ghế với màu sắc theo trạng thái

─────────────────────────────────────────────

[Browser]
    │
    │ (7) POST /api/v1/bookings/hold
    │     Body: {screeningId, seatIds: [...]}
    ▼
[API Server — BookingController]
    │
    │ (8) Validate:
    │     ├── screening tồn tại, chưa bắt đầu, thuộc cinema đang ACTIVE
    │     ├── seatIds.length ≤ MAX_SEATS_PER_ORDER (brand config, mặc định 8)
    │     ├── Tất cả seatId thuộc screening
    │     └── Quy tắc ghế (brand config):
    │           BLOCK_SINGLE_SEAT_IN_MIDDLE: không cho chừa 1 ghế giữa 2 nhóm
    │           BLOCK_SINGLE_SEAT_AT_EDGE: không cho chừa 1 ghế ở rìa hàng
    │           Bỏ qua nếu IGNORE_BLOCK_WHEN_OCCUPANCY_LESS_THAN thỏa mãn
    │           Bỏ qua nếu IGNORE_RULE_BEFORE_SHOWTIME thỏa mãn
    │           Bỏ qua ghế thuộc loại trong SEAT_TYPE_ROW_EXEMPT
    │           → Vi phạm: HTTP 422 {violatingSeatIds: [...], message}
    ▼
[Redis — SETNX "seat:hold:{screeningId}:{seatId}" userId]
    │
    │ (9) SETNX atomic per seat
    │     └── Nếu key đã tồn tại → seat bị hold bởi người khác
    │         → HTTP 409 Conflict
    │
    │ (10) Tất cả ghế SETNX thành công
    │      → SET EX {SEAT_HOLD_TTL} (brand config, mặc định 900s = 15 phút)
    ▼
[PostgreSQL]
    │
    │ (11) INSERT booking (status=PENDING_PAYMENT, expires_at=now+SEAT_HOLD_TTL)
    │      INSERT booking_items (seat_ids...)
    │
    │ (12) Response: {bookingId, expiresAt, totalAmount}
    ▼
[Browser] ──► Hiển thị form thông tin + countdown timer
```

### A.2 Luồng thanh toán và xác nhận

```
[Browser]
    │
    │ (1) POST /api/v1/payments/initiate
    │     Body: {bookingId, gateway: "VNPAY", returnUrl}
    ▼
[API Server — PaymentController]
    │
    │ (2) Validate: booking tồn tại, status=PENDING_PAYMENT, chưa hết hạn
    ▼
[PaymentGatewayService]
    │
    │ (3) Tạo payment request → gọi VNPay/MoMo/ZaloPay SDK
    │     Gắn idempotency_key = bookingId để tránh duplicate
    ▼
[External Payment Gateway]  (VNPay / MoMo / ZaloPay)
    │
    │ (4) Trả về payment_url
    ▼
[API Server] ──► (5) INSERT payment_transaction (status=INITIATED, gateway_ref=...)
    │
    │ (6) Response: {paymentUrl}
    ▼
[Browser] ──► (7) Redirect user đến paymentUrl

─────────────────────────────────────────────

[Payment Gateway] (User hoàn thành thanh toán trên gateway)
    │
    │ (8) POST /api/v1/payments/webhook/{gateway}
    │     Body: {transaction_id, status, signature, ...}
    ▼
[API Server — WebhookController]
    │
    │ (9) Xác minh HMAC signature
    │     Nếu sai → HTTP 400, không xử lý, ghi log
    ▼
    │ (10) Kiểm tra idempotency: đã xử lý transaction này chưa?
    │      (SELECT FROM payment_events WHERE gateway_transaction_id = ?)
    │      Nếu đã xử lý → HTTP 200 (trả OK để gateway không retry), không xử lý thêm
    ▼
[RabbitMQ — booking.exchange] ──► (11) Publish message: {bookingId, status: "SUCCESS"/"FAILED"}
    │
    ▼
[PostgreSQL]
    │ (12) UPDATE payment_transaction.status = COMPLETED/FAILED
    │      INSERT payment_events (webhook_payload log)
    │
    ▼ (Async — RabbitMQ consumer)
[BookingWorker]
    │
    │ (13) Race condition check:
    │      Nếu Redis seat hold key đã hết TTL nhưng booking vẫn PENDING:
    │      → Webhook vẫn được xử lý (webhook là nguồn sự thật duy nhất)
    │      → INSERT audit_alert_log (type=WEBHOOK_AFTER_TTL, bookingId, gatewayRef)
    │      → Tái tạo ghế BOOKED ngay trong transaction bên dưới
    │
    │      UPDATE booking.status = CONFIRMED / PAYMENT_FAILED
    │      UPDATE screening_seat_status (seatIds) → BOOKED  (nếu CONFIRMED)
    │      DELETE Redis keys "seat:hold:{screeningId}:{seatId}" (nếu còn tồn tại)
    ▼
    │ (14) Nếu CONFIRMED:
    │      ├── INSERT loyalty_transaction (nếu là Member)
    │      ├── UPDATE voucher.status = USED (nếu có voucher áp dụng)
    │      ├── Nếu là Guest booking:
    │      │     Tạo Guest Access Token (JWT HS256, exp=15 phút)
    │      │     Payload: {bookingId, email, role: "GUEST_VIEW"}
    │      │     SET Redis "guest:access:{token}" = bookingId, TTL 900s
    │      │     → Gắn vào ticket.send message để TicketWorker nhúng vào email
    │      └── Publish "ticket.send" message to RabbitMQ
    ▼
[TicketWorker]
    │
    │ (15) Tạo QR Code từ: {bookingId, seatIds, screeningId}
    │      Upload QR image lên Cloudinary
    ▼
[Resend API]
    │ (16) Gửi email vé → địa chỉ email của booking
    │      Nếu Guest: email chứa link `/booking/success?accessToken={token}`
    │      Nếu Member: email chứa link đến lịch sử vé đăng nhập
    ▼
[End] — User nhận email trong inbox
```

---

## Flow B: Payment Timeout (Seat Hold Expiry)

```
[Scheduler — @Scheduled mỗi 1 phút]
    │
    │ (1) SELECT * FROM bookings
    │     WHERE status = 'PENDING_PAYMENT'
    │       AND expires_at < NOW()
    ▼
[API Server — BookingExpiryJob]
    │
    │ (2) Với mỗi expired booking:
    ├── UPDATE booking.status = 'EXPIRED'
    ├── DELETE Redis keys "seat:hold:{screeningId}:{seatId}:{bookingId}"
    └── UPDATE screening_seat_status (seatIds) → AVAILABLE
    │
    │ (3) Nếu có voucher bị lock → UPDATE voucher.status = AVAILABLE (unlock)
    ▼
[System] — Ghế giải phóng, hiển thị lại cho người dùng khác
```

---

## Flow C: Movie Distribution Pipeline

```
[Super Admin — Dashboard]
    │
    │ (1) POST /api/v1/admin/movies
    │     Body: {title, genres, duration, ageRating, description, posterUrl, trailerUrl}
    ▼
[API Server — MovieController]
    │
    │ (2) INSERT movies (status=PUBLISHED)
    │     INSERT movie_genres (movie_id, genre_id) × N
    ▼
[PostgreSQL — movies table]
    │ Movie ngay lập tức có trong catalog

─────────────────────────────────────────────

[Brand Admin — Dashboard]
    │
    │ (3) GET /api/v1/movies/catalog?status=PUBLISHED&pulled=false
    ▼
    │ (4) POST /api/v1/brands/{brandId}/movies/{movieId}/pull
    ▼
[API Server]
    │
    │ (5) INSERT brand_movies (brand_id, movie_id, pulled_at)
    │     Invalidate cache: "brand:{brandId}:catalog"
    ▼
    │
    │ (6) POST /api/v1/brands/{brandId}/cinemas/{cinemaId}/movies/{movieId}
    ▼
[API Server]
    │
    │ (7) Validate: cinema thuộc brand, movie đã pulled về brand
    │     INSERT cinema_movies (cinema_id, movie_id)
    ▼
[PostgreSQL] — Cinema Manager giờ thấy phim trong danh sách lập lịch

─────────────────────────────────────────────

[Cinema Manager]
    │
    │ (8) POST /api/v1/cinemas/{cinemaId}/screenings
    │     Body: {movieId, roomId, startTime}
    ▼
[API Server — ScreeningController]
    │
    │ (9) Validate: movie đã được phân bổ cho cinema
    │              room thuộc cinema
    │              endTime = startTime + movie.duration + 15min buffer
    │              Không trùng phòng chiếu (overlap check)
    ▼
[PostgreSQL]
    │ (10) INSERT screenings
    │      INSERT screening_seat_status: 1 record × allSeatsInRoom (status=AVAILABLE)
    ▼
[Redis — Invalidate cache "screening:seats:{newScreeningId}"]
    │
    ▼ Suất chiếu xuất hiện trên trang Customer
```

---

## Flow D: Brand Registration & Review (UC-020 + UC-035)

### D.1 User gửi form đăng ký Brand

```
[Browser — Đối tác (P-06), đã đăng nhập]

──── Bước 1: Thông tin Brand ────────────────────────────────

    │ (1) GET /api/v1/brands/check-name?name={name}   (onBlur)
    ▼
[API Server — BrandController]
    │
    │ (2) SELECT COUNT(*) FROM brands WHERE name = ? AND status != 'DRAFT'
    ▼
[PostgreSQL]
    │ (3) Trả về {exists: true/false}
    ▼
[Browser] — Hiển thị lỗi inline nếu tên trùng; cho phép Submit nếu không trùng

    │ (4) POST /api/v1/brands/draft
    │     Body: {name, logoUrl, description}
    │     JWT xác định owner_id = user hiện tại
    ▼
[API Server]
    │
    │ (5) INSERT brands (name, logo_url, description, owner_id, status=DRAFT)
    ▼
[PostgreSQL]
    │ (6) Response: {brandId, status: DRAFT}
    ▼
[Browser] ──► Chuyển Bước 2; lưu brandId vào state

──── Bước 2: Giấy tờ pháp lý Brand (3 loại bắt buộc) ────────────────────────────────

    │ (7) POST /api/v1/brands/{brandId}/documents
    │     multipart/form-data: [{file, document_type, note}] × 3
    │     document_type ∈ {BUSINESS_REGISTRATION_CERTIFICATE, FILM_SCREENING_LICENSE, TRADEMARK_CERTIFICATE}
    ▼
[API Server — @RequestPart xử lý song song file và JSON metadata]
    │
    loop Mỗi file (3 files)
        │ (8) Upload file lên Cloudinary SDK
        ▼
    [Cloudinary]
        │ (9) Trả về secure_url
        ▼
    [API Server]
        │ (10) INSERT brand_documents (brand_id, document_type, note, file_url, status=DRAFT)
    end
    │
    │ (11) Response: {documentIds[]}
    ▼
[Browser] ──► Chuyển Bước 3

──── Bước 3: Submit ────────────────────────────────────────────

    │ (20) POST /api/v1/brands/{brandId}/submit
    ▼
[API Server — BrandSubmitService]
    │
    │ (21) BEGIN TRANSACTION
    │      UPDATE brands SET status = 'PENDING'
    │      UPDATE cinemas SET status = 'PENDING' WHERE brand_id = ? AND is_primary = true
    │      INSERT status_action_logs (entity_type='BRAND', DRAFT→PENDING, actor=owner_id)
    │      INSERT status_action_logs (entity_type='CINEMA', DRAFT→PENDING, actor=owner_id)
    │      COMMIT TRANSACTION
    ▼
[RabbitMQ — brand.exchange]
    │ (22) Publish: {brandId, ownerEmail} → brand.notification queue
    ▼
[NotificationWorker → Resend]
    │ (23) Gửi email xác nhận hồ sơ đã nhận → owner email
    ▼
[Browser] ──► Trang "Hồ sơ đang chờ duyệt"
```

---

### D.2 Super Admin duyệt Brand (UC-035)

```
[Super Admin — Admin Dashboard]
    │
    │ (1) GET /api/v1/admin/brands?status=PENDING    (paged, FIFO)
    ▼
[API Server]
    │
    │ (2) SELECT brands JOIN brand_documents JOIN cinemas WHERE status=PENDING
    ▼
[PostgreSQL]
    │ (3) [{brandId, name, ownerEmail, submittedAt, ...}]
    ▼
[Super Admin] — Chọn hồ sơ cần xét duyệt

    │ (4) GET /api/v1/admin/brands/{brandId}
    ▼
[API Server]
    │
    │ (5) SELECT brand + brand_documents + cinema (is_primary=true) + cinema_documents WHERE cinema.is_primary=true
    ▼
[PostgreSQL + Cloudinary URLs]
    │ (6) Response: {brand, brandDocuments[{type, note, fileUrl}], cinema, cinemaDocuments[{type, note, fileUrl}]}
    ▼
[Super Admin] — Preview tài liệu (Cloudinary viewer)

    ─── Nhánh Duyệt Toàn Phần ──────────────────────────────────

    │ (7A) PATCH /api/v1/admin/brands/{brandId}/approve
    ▼
[API Server]
    │
    │ (8A) BEGIN TRANSACTION
    │      UPDATE brand_documents SET verification_status = 'VERIFIED', verified_by = superAdminId
    │      UPDATE cinema_documents SET verification_status = 'VERIFIED', verified_by = superAdminId WHERE document_number IS NOT NULL
    │      UPDATE brands SET status = 'ACTIVE'
    │      UPDATE cinemas SET status = 'ACTIVE' WHERE brand_id = ? AND is_primary = true
    │      INSERT user_role_scopes (user_id=owner_id, role=BRAND_ADMIN, brand_id=brandId)
    │      INSERT status_action_logs (entity_type='BRAND', PENDING→ACTIVE, actor=superAdminId)
    │      INSERT status_action_logs (entity_type='CINEMA', PENDING→ACTIVE, actor=superAdminId)
    │      COMMIT TRANSACTION
    ▼
[RabbitMQ — brand.exchange]
    │ (9A) Publish: {ownerEmail, result: "approved", brandId}
    ▼
[NotificationWorker → Resend]
    │ (10A) Gửi email chúc mừng "Brand đã được kích hoạt" → owner
    ▼
[End] — Brand ACTIVE; owner đăng nhập lại nhận scope BRAND_ADMIN

    ─── Nhánh Từ Chối ──────────────────────────────────────────

    │ (7B) PATCH /api/v1/admin/brands/{brandId}/reject
    │      Body: {reason}
    ▼
[API Server]
    │
    │ (8B) BEGIN TRANSACTION
    │      -- Brand giữ nguyên PENDING (không đổi status)
    │      INSERT status_action_logs (entity_type='BRAND', PENDING→PENDING, reason, actor=superAdminId)
    │      COMMIT TRANSACTION
    ▼
[RabbitMQ — brand.exchange]
    │ (9B) Publish: {ownerEmail, result: "rejected", reason}
    ▼
[NotificationWorker → Resend]
    │ (10B) Gửi email từ chối + lý do → owner
    ▼
[End] — Đối tác bổ sung tài liệu và submit lại (lặp D.1 từ bước có vấn đề)
```

---

## Flow E: Check-in & In vé tại rạp (UC-016)

```
[Staff Web — Ticket Staff (P-07)]
    │
    │ (1) GET /api/v1/bookings/lookup?qr={qrPayload}   hoặc   ?bookingId={id}
    │     Header: Authorization: Bearer <TICKET_STAFF JWT>
    ▼
[API Server — CheckInController]
    │
    │ (2) Validate RBAC: role = TICKET_STAFF; token scope = cinemaId khớp cinema hiện hành
    ▼
[PostgreSQL]
    │ (3) SELECT booking JOIN booking_items JOIN screenings JOIN movies
    │     WHERE booking_id = ? (hoặc decode từ QR payload)
    │     → {bookingId, status, cinemaId, checkedInBy, movieTitle,
    │         roomName, seatNumbers, screeningStartTime, totalAmount, customerName}
    ▼
[API Server]
    │ (4) Validate:
    │     ├── booking.cinema_id ≠ staff.cinema_scope → HTTP 403 "Vé không thuộc chi nhánh này"
    │     ├── booking.status = CHECKED_IN
    │     │     → HTTP 409 "Vé đã sử dụng lúc [checkedInAt] bởi NV [checkedInBy]"
    │     └── booking.status ≠ CONFIRMED → HTTP 422 "Vé không hợp lệ (trạng thái: {status})"
    ▼
[Staff Web] ──► (5) Hiển thị thông tin: Tên phim, Phòng, Ghế, Giờ chiếu, Tổng tiền
    │              Nút "Xác nhận Check-in"

    │ (6) POST /api/v1/bookings/{bookingId}/check-in
    │     Header: Authorization: Bearer <TICKET_STAFF JWT>
    ▼
[API Server]
    │
    │ (7) BEGIN TRANSACTION
    │     UPDATE bookings SET status = 'CHECKED_IN',
    │            checked_in_by = staffId, checked_in_at = NOW()
    │     INSERT status_action_logs (entity_type='BOOKING', CONFIRMED→CHECKED_IN,
    │            actor=staffId, cinema_id=staff.cinema_scope)
    │     COMMIT TRANSACTION
    ▼
[PrintService]
    │ (8) Gửi lệnh in đến máy in nhiệt (thermal printer) qua print queue
    │     Payload: {bookingId, movieTitle, roomName, seatNumbers, screeningTime, qrCode}
    │
    │     Nếu máy in báo lỗi (offline / hết giấy / kẹt giấy):
    │     → Check-in vẫn ghi nhận thành công (HTTP 200)
    │     → Response thêm: {printStatus: "ERROR", printMessage: "Máy in không phản hồi"}
    ▼
[Staff Web]
    │ (9) Nếu printStatus = ERROR:
    │     → Hiển thị banner cảnh báo + nút "In lại"
    │     Nút "In lại": POST /api/v1/bookings/{bookingId}/reprint
    │     → Chỉ gửi lại lệnh in; không thay đổi trạng thái booking
    │     → Có thể bấm nhiều lần đến khi in thành công
    ▼
[End] — Khách hàng nhận vé vật lý; Booking = CHECKED_IN;
        Dữ liệu check-in hiển thị trong báo cáo UC-015
```

---

## Tóm lược Data Ownership

| Domain | Primary Store | Cache (Redis) | Async (RabbitMQ) |
|---|---|---|---|
| Seat availability | PostgreSQL (source of truth) | 30s cache + hold keys (TTL = SEAT_HOLD_TTL) | — |
| Booking state | PostgreSQL | Seat hold TTL keys | booking.confirm queue |
| Payment events | PostgreSQL | — | booking.exchange |
| Guest Access Token | Redis only (TTL 900s) | — | — |
| Audit alert (webhook-after-TTL) | PostgreSQL (audit_alert_log) | — | — |
| Check-in events | PostgreSQL (status_action_logs) | — | — |
| Movie catalog | PostgreSQL | 5 min page cache | — |
| Brand documents (KYB) | PostgreSQL + Cloudinary URLs | — | brand.notification |
| Cinema documents (KYB) | PostgreSQL + Cloudinary URLs | — | brand.notification |
| Brand/Cinema status | PostgreSQL | — | brand.exchange |
| Brand config (UC-028) | PostgreSQL (brand_configs) | Active config cache (invalidate on change) | — |
| JWT blacklist | Redis only | — | — |
| Loyalty points | PostgreSQL | — | — |
