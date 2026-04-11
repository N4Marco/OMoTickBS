# Data Flow Diagrams — OMoTickBS

> Mô tả luồng dữ liệu qua các thành phần hệ thống cho 4 critical flows. Ký hiệu: `[Component]` = thành phần xử lý, `(Data)` = dữ liệu, `→` = hướng đi.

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
    │ (8) Validate: screening tồn tại, chưa bắt đầu
    │               seatIds ≤ 8, thuộc screening
    ▼
[Redis — SETNX "seat:hold:{screeningId}:{seatId}" userId]
    │
    │ (9) SETNX atomic per seat
    │     └── Nếu key đã tồn tại → seat bị hold bởi người khác
    │         → HTTP 409 Conflict
    │
    │ (10) Tất cả ghế SETNX thành công → SET EX 900 (15 phút)
    ▼
[PostgreSQL]
    │
    │ (11) INSERT booking (status=PENDING_PAYMENT, expires_at=now+15min)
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
    │ (13) UPDATE booking.status = CONFIRMED/PAYMENT_FAILED
    │      UPDATE screening_seat_status (seatIds) → BOOKED
    │      DELETE Redis keys "seat:hold:{screeningId}:{seatId}"
    ▼
    │ (14) Nếu CONFIRMED:
    │      ├── INSERT loyalty_transaction (nếu là Member)
    │      ├── UPDATE voucher.status = USED (nếu có voucher áp dụng)
    │      └── Publish "ticket.send" message to RabbitMQ
    ▼
[TicketWorker]
    │
    │ (15) Tạo QR Code từ: {bookingId, seatIds, screeningId}
    │      Upload QR image lên Cloudinary
    ▼
[Resend API]
    │ (16) Gửi email vé → địa chỉ email của booking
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

## Flow D: Cinema KYB Verification

```
[Brand Admin — Registration Form]
    │
    │ (1) POST /api/v1/brands/register
    │     multipart/form-data: brand info + cinema info + documents
    ▼
[API Server — CinemaRegistrationController]
    │
    │ (2) BEGIN TRANSACTION
    │     INSERT brands
    │     INSERT users (brand_admin, cinema_manager)
    │     INSERT user_role_scopes (brand scope, cinema scope)
    │     INSERT cinemas (status=PENDING)
    │     INSERT cinema_verification_documents (status=PENDING)
    ▼
[Cloudinary SDK]
    │ (3) Upload files → trả về secure_url per file
    ▼
[PostgreSQL]
    │ (4) INSERT verification_media (document_id, file_url, file_type)
    │     COMMIT TRANSACTION
    ▼
[RabbitMQ — kyb.exchange]
    │ (5) Publish: {cinemaId, documentId} → kyb.notification queue
    ▼
[NotificationWorker]
    │ (6) Gửi email xác nhận hồ sơ đã nhận → Brand Admin email
    ▼
[PostgreSQL — Super Admin sees PENDING in KYB queue]

─────────────────────────────────────────────

[Super Admin — KYB Review Dashboard]
    │
    │ (7) GET /api/v1/admin/kyb?status=PENDING (paged)
    │     GET /api/v1/admin/kyb/{documentId} (chi tiết + media URLs)
    ▼
    │ (8) PATCH /api/v1/admin/kyb/{documentId}/approve   (hoặc /reject)
    │     Body: {reason?: string}
    ▼
[API Server — KYBController]
    │
    │ (9) BEGIN TRANSACTION
    │     UPDATE cinema_verification_documents.status = VERIFIED/REJECTED
    │     UPDATE cinemas.status = ACTIVE (nếu approve)
    │     INSERT cinema_status_action_logs (actor, prev/next status, reason)
    │     COMMIT TRANSACTION
    ▼
[RabbitMQ — kyb.exchange]
    │ (10) Publish: {brandAdminEmail, result: "approved"/"rejected", reason?}
    ▼
[NotificationWorker → Resend]
    │ (11) Gửi email kết quả KYB → Brand Admin
    ▼
[End] — Cinema ACTIVE nếu approved; Brand nhận feedback nếu rejected
```

---

## Tóm lược Data Ownership

| Domain | Primary Store | Cache (Redis) | Async (RabbitMQ) |
|---|---|---|---|
| Seat availability | PostgreSQL (source of truth) | 30s cache + hold keys | — |
| Booking state | PostgreSQL | Seat hold TTL keys | booking.confirm queue |
| Payment events | PostgreSQL | — | booking.exchange |
| Movie catalog | PostgreSQL | 5 min page cache | — |
| KYB documents | PostgreSQL + Cloudinary URLs | — | kyb.notification |
| JWT blacklist | Redis only | — | — |
| Loyalty points | PostgreSQL | — | — |
