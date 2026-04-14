# Sequence Diagrams — OMoTickBS

> Sơ đồ tuần tự (Mermaid) cho 4 luồng critical. Render bằng Mermaid-compatible viewer (GitHub, VS Code Extension, Mermaid Live).

---

## SD-01: Booking + Payment Sequence (với Seat Hold timeout)

```mermaid
sequenceDiagram
    actor User
    participant Client
    participant API as API Server
    participant Redis
    participant DB as PostgreSQL
    participant GW as Payment Gateway
    participant MQ as RabbitMQ
    participant Worker as BookingWorker
    participant Email as Resend

    User->>Client: Chọn ghế
    Client->>API: POST /bookings/hold {screeningId, seatIds}
    
    loop Mỗi seatId
        API->>Redis: SETNX seat:hold:{screeningId}:{seatId} {userId}
        Redis-->>API: OK / Already exists
    end
    
    alt Có ghế bị hold bởi người khác
        API-->>Client: 409 Conflict - Ghế không còn trống
        Client-->>User: Thông báo lỗi, yêu cầu chọn lại
    else Tất cả ghế hold thành công
        API->>Redis: EXPIRE 900s (15 phút) cho tất cả keys
        API->>DB: INSERT booking (PENDING_PAYMENT, expires_at = now+15m)
        DB-->>API: bookingId
        API-->>Client: {bookingId, expiresAt, totalAmount}
        Client-->>User: Form thông tin + Countdown 15:00
    end

    User->>Client: Submit thông tin + chọn gateway
    Client->>API: POST /payments/initiate {bookingId, gateway}
    API->>DB: INSERT payment_transaction (INITIATED)
    API->>GW: Tạo payment request (idempotency_key=bookingId)
    GW-->>API: {paymentUrl}
    API-->>Client: {paymentUrl}
    Client-->>User: Redirect đến Gateway

    alt Countdown hết 15 phút (song song với thanh toán)
        Note over API: @Scheduled job mỗi 1 phút
        API->>DB: SELECT expired bookings WHERE expires_at < NOW()
        API->>DB: UPDATE booking → EXPIRED
        API->>Redis: DEL seat:hold keys
        API->>DB: UPDATE screening_seat_status → AVAILABLE
    end

    User->>GW: Hoàn thành thanh toán
    GW->>API: POST /payments/webhook/{gateway} {txnId, status, signature}
    API->>API: Verify HMAC signature
    
    alt Signature không hợp lệ
        API-->>GW: 400 Bad Request
    else Signature hợp lệ
        API->>DB: SELECT payment_events WHERE gateway_transaction_id = ?
        
        alt Đã xử lý (duplicate webhook)
            API-->>GW: 200 OK (idempotent)
        else Chưa xử lý
            API->>DB: INSERT payment_events (log)
            API->>MQ: Publish booking.confirm {bookingId, status}
            API-->>GW: 200 OK
            
            MQ->>Worker: Consume booking.confirm
            
            alt status = SUCCESS
                Worker->>DB: UPDATE booking → CONFIRMED
                Worker->>DB: UPDATE screening_seat_status → BOOKED
                Worker->>Redis: DEL seat:hold keys
                Worker->>DB: INSERT loyalty_transaction (nếu Member)
                Worker->>DB: UPDATE voucher → USED (nếu dùng voucher)
                Worker->>MQ: Publish ticket.send {bookingId}
                MQ->>Worker: Consume ticket.send
                Worker->>Email: Send email vé QR Code
                Email-->>User: 📧 Email vé QR Code
            else status = FAILED
                Worker->>DB: UPDATE booking → PAYMENT_FAILED
                Worker->>Redis: DEL seat:hold keys
                Worker->>DB: UPDATE screening_seat_status → AVAILABLE
            end
        end
    end
```

---

## SD-02: Brand Self-Service Onboarding & Review Sequence (UC-020 + UC-035)

```mermaid
sequenceDiagram
    actor Partner as Đối tác (P-06)
    actor SuperAdmin as Super Admin (P-05)
    participant Client
    participant API as API Server
    participant Cloud as Cloudinary
    participant DB as PostgreSQL
    participant MQ as RabbitMQ
    participant Worker as NotificationWorker
    participant Email as Resend

    Note over Partner,Client: Bước 2 — Thông tin Brand

    Partner->>Client: Nhập tên brand (onBlur)
    Client->>API: GET /brands/check-name?name={name}
    API->>DB: SELECT name FROM brands WHERE name = ?
    DB-->>API: exists: true/false
    API-->>Client: {exists}
    
    alt Tên đã tồn tại
        Client-->>Partner: Lỗi inline — block Submit
    else Tên chưa tồn tại
        Partner->>Client: Submit thông tin Brand
        Client->>API: POST /brands/draft {name, logoUrl, description}
        Note right of API: JWT → owner_id = user hiện tại
        API->>DB: INSERT brands (status=DRAFT, owner_id)
        DB-->>API: brandId
        API-->>Client: {brandId, status: DRAFT}
        Client-->>Partner: Chuyển Bước 3
    end

    Note over Partner,Client: Bước 3 — Giấy tờ pháp lý Brand (3 loại bắt buộc)

    Partner->>Client: Upload 3 giấy tờ Brand + note
    Client->>API: POST /brands/{brandId}/documents (multipart)
    
    loop Mỗi file (BUSINESS_REGISTRATION_CERTIFICATE / FILM_SCREENING_LICENSE / TRADEMARK_CERTIFICATE)
        API->>Cloud: Upload file (@RequestPart)
        Cloud-->>API: secure_url
        API->>DB: INSERT brand_documents (brand_id, document_type, note, file_url, status=DRAFT)
    end
    
    API-->>Client: {documentIds[]}
    Client-->>Partner: Chuyển Bước 4

    Note over Partner,Client: Bước 4 — Thông tin Rạp chính

    Partner->>Client: Nhập thông tin rạp chính
    Client->>API: POST /brands/{brandId}/cinemas {name, address, ...}
    API->>DB: INSERT cinemas (is_primary=true, status=DRAFT)
    DB-->>API: cinemaId
    API-->>Client: {cinemaId}
    Client-->>Partner: Chuyển Bước 5

    Note over Partner,Client: Bước 5 — Giấy tờ pháp lý Rạp chính (5 loại, 2 tùy chọn)

    Partner->>Client: Upload 5 giấy tờ Rạp + note (FOOD_SAFETY_LICENSE & CINEMA_LOCATION_LICENSE cho phép null)
    Client->>API: POST /cinemas/{cinemaId}/documents (multipart)
    
    loop Mỗi file có nội dung (BRANCH_BUSINESS_CERTIFICATE / FIRE_SAFETY_CERTIFICATE / PREMISES_LEASE_CONTRACT / ...)
        API->>Cloud: Upload file (@RequestPart)
        Cloud-->>API: secure_url
        API->>DB: INSERT cinema_documents (cinema_id, document_type, note, file_url, status=DRAFT)
    end
    Note right of API: Record tùy chọn không có file vẫn INSERT với document_number = null
    
    API-->>Client: {documentIds[]}
    Client-->>Partner: Chuyển Bước 6

    Note over Partner,Client: Bước 6 — Submit

    Partner->>Client: Tích điều khoản → Bấm Submit
    Client->>API: POST /brands/{brandId}/submit
    API->>DB: BEGIN TRANSACTION
    API->>DB: UPDATE brands SET status = PENDING
    API->>DB: UPDATE cinemas SET status = PENDING WHERE is_primary = true
    API->>DB: INSERT status_action_logs (entity_type=BRAND, DRAFT→PENDING)
    API->>DB: INSERT status_action_logs (entity_type=CINEMA, DRAFT→PENDING)
    API->>DB: COMMIT TRANSACTION
    DB-->>API: OK
    API->>MQ: Publish brand.notification {brandId, ownerEmail}
    MQ->>Worker: Consume
    Worker->>Email: Gửi email xác nhận hồ sơ đã nhận
    Email-->>Partner: 📧 "Hồ sơ đang chờ duyệt"
    API-->>Client: {brandId, status: PENDING}
    Client-->>Partner: Trang "Đang chờ duyệt"

    Note over SuperAdmin: UC-035 — Super Admin xét duyệt

    SuperAdmin->>Client: GET /admin/brands?status=PENDING
    Client->>API: GET /admin/brands?status=PENDING
    API->>DB: SELECT brands WHERE status=PENDING ORDER BY updated_at ASC
    DB-->>API: [{brandId, name, ownerEmail, ...}]
    API-->>Client: danh sách hồ sơ pending

    SuperAdmin->>Client: Mở hồ sơ
    Client->>API: GET /admin/brands/{brandId}
    API->>DB: SELECT brand + brand_documents + cinema (is_primary) + cinema_documents
    DB-->>API: {brand, brandDocuments[], cinema, cinemaDocuments[]}
    API-->>Client: chi tiết hồ sơ + Cloudinary URLs
    Client-->>SuperAdmin: Preview tài liệu

    alt Super Admin Duyệt
        SuperAdmin->>Client: PATCH /admin/brands/{brandId}/approve
        Client->>API: PATCH /admin/brands/{brandId}/approve
        API->>DB: BEGIN TRANSACTION
        API->>DB: UPDATE brand_documents SET verification_status = VERIFIED, verified_by = superAdminId
        API->>DB: UPDATE cinema_documents SET verification_status = VERIFIED, verified_by = superAdminId WHERE document_number IS NOT NULL
        API->>DB: UPDATE brands SET status = ACTIVE
        API->>DB: UPDATE cinemas SET status = ACTIVE WHERE is_primary = true
        API->>DB: INSERT user_role_scopes (owner_id, BRAND_ADMIN, brand_id)
        API->>DB: INSERT status_action_logs (entity_type=BRAND, PENDING→ACTIVE, actor=superAdminId)
        API->>DB: INSERT status_action_logs (entity_type=CINEMA, PENDING→ACTIVE, actor=superAdminId)
        API->>DB: COMMIT TRANSACTION
        API->>MQ: Publish brand.result {ownerEmail, result: "approved"}
        MQ->>Worker: Consume
        Worker->>Email: Gửi email chúc mừng
        Email-->>Partner: 📧 "Brand đã được kích hoạt!"
        API-->>Client: 200 OK
        Client-->>SuperAdmin: "Đã duyệt thành công"

    else Super Admin Từ chối
        SuperAdmin->>Client: PATCH /admin/brands/{brandId}/reject {reason}
        Client->>API: PATCH /admin/brands/{brandId}/reject {reason}
        API->>DB: BEGIN TRANSACTION
        API->>DB: INSERT status_action_logs (entity_type=BRAND, PENDING→PENDING, reason, actor=superAdminId)
        API->>DB: COMMIT TRANSACTION
        API->>MQ: Publish brand.result {ownerEmail, result: "rejected", reason}
        MQ->>Worker: Consume
        Worker->>Email: Gửi email từ chối + lý do
        Email-->>Partner: 📧 "Hồ sơ bị từ chối: [lý do]"
        API-->>Client: 200 OK
        Note over Partner: Đối tác bổ sung tài liệu và submit lại
    end
```

---

## SD-03: Guest Booking (No Auth) Sequence

```mermaid
sequenceDiagram
    actor Guest
    participant Client
    participant API as API Server
    participant Redis
    participant DB as PostgreSQL
    participant GW as Payment Gateway
    participant Email as Resend

    Guest->>Client: Tìm kiếm phim
    Client->>API: GET /movies?q=&province=&date=
    API->>Redis: GET movie:catalog:page:{filters}
    
    alt Cache miss
        Redis-->>API: nil
        API->>DB: SELECT movies JOIN screenings WHERE conditions
        DB-->>API: paginated results
        API->>Redis: SET movie:catalog:... TTL 5min
    else Cache hit
        Redis-->>API: cached JSON
    end
    
    API-->>Client: [{movie, screenings}]
    Client-->>Guest: Danh sách phim + suất chiếu

    Guest->>Client: Chọn suất chiếu → Xem seat map
    Client->>API: GET /screenings/{id}/seats
    API->>Redis: GET screening:seats:{id}
    
    alt Cache miss
        Redis-->>API: nil
        API->>DB: SELECT seat_status WHERE screening_id = ?
        DB-->>API: seats
        API->>Redis: SET screening:seats:{id} TTL 30s
    end
    
    API->>Redis: KEYS seat:hold:{screeningId}:* (overlay held seats)
    Redis-->>API: [held seat keys]
    API-->>Client: Seat map JSON (AVAILABLE/HELD/BOOKED)
    Client-->>Guest: Sơ đồ ghế

    Guest->>Client: Chọn ghế (1-8 ghế)
    Client->>API: POST /bookings/hold {screeningId, seatIds}
    API->>Redis: SETNX + EXPIRE (như SD-01)
    API->>DB: INSERT booking (guest_email=null vì chưa biết)
    API-->>Client: {bookingId, expiresAt}
    Client-->>Guest: Form nhập thông tin + Countdown

    Guest->>Client: Nhập Họ tên + Email + SĐT + Chọn gateway
    Client->>API: POST /bookings/{bookingId}/guest-info
    Note right of API: Validate: email format, phone VN format
    API->>DB: UPDATE booking SET guest_name, guest_email, guest_phone
    API-->>Client: OK

    Client->>API: POST /payments/initiate {bookingId, gateway}
    API->>GW: Tạo payment URL
    GW-->>API: paymentUrl
    API-->>Client: {paymentUrl}
    Client-->>Guest: Redirect đến Gateway

    Guest->>GW: Thanh toán thành công
    GW->>API: POST /payments/webhook/{gateway}
    API->>API: Verify HMAC
    API->>DB: Confirm booking (như SD-01 phần cuối)
    API->>Email: Send ticket QR tới guest_email
    Email-->>Guest: 📧 Vé QR Code
```

---

## SD-04: Loyalty Point Accrual + Redemption Sequence

```mermaid
sequenceDiagram
    actor Member
    participant Client
    participant API as API Server
    participant DB as PostgreSQL

    Note over Member, DB: === PHẦN 1: Tích điểm sau đặt vé ===
    
    Note over API, DB: Sau khi Booking CONFIRMED (từ RabbitMQ consumer)
    
    API->>DB: SELECT bookings WHERE id = ? AND user_id IS NOT NULL
    DB-->>API: booking {userId, totalPaid, voucherDiscount}
    
    Note right of API: Tính điểm: floor(totalPaid / 10000)
    Note right of API: Không tính phần được giảm bởi voucher
    
    API->>DB: SELECT loyalty_accounts WHERE user_id = ?
    DB-->>API: {currentPoints}
    
    API->>DB: UPDATE loyalty_accounts SET points = points + earnedPoints
    API->>DB: INSERT loyalty_transactions (type=CREDIT, amount=earnedPoints, booking_id)
    
    Client->>API: GET /loyalty/balance (Member refresh trang)
    API->>DB: SELECT loyalty_accounts WHERE user_id = ?
    DB-->>API: {points, lifetimePoints}
    API-->>Client: {points: 350, lifetimePoints: 1200}
    Client-->>Member: "Bạn có 350 điểm"

    Note over Member, DB: === PHẦN 2: Đổi điểm lấy voucher ===

    Member->>Client: Vào trang "Điểm & Voucher"
    Client->>API: GET /loyalty/balance
    API-->>Client: {points: 350}
    
    Member->>Client: Chọn đổi 100pt → voucher 10k
    Client->>API: POST /loyalty/redeem {amount: 100}
    
    API->>DB: BEGIN TRANSACTION
    API->>DB: SELECT loyalty_accounts WHERE user_id = ? FOR UPDATE
    DB-->>API: {points: 350}
    
    alt Đủ điểm (350 >= 100)
        API->>DB: UPDATE loyalty_accounts SET points = 350 - 100 = 250
        API->>DB: INSERT loyalty_transactions (type=DEBIT, amount=100, reason=VOUCHER_REDEEM)
        API->>DB: INSERT vouchers (type=LOYALTY, discount=10000, expires_at=now+30days, status=ACTIVE)
        API->>DB: COMMIT
        DB-->>API: {voucherId, code: "VCHR-XXXX"}
        API-->>Client: {voucherId, code, expiresAt, discountAmount: 10000}
        Client-->>Member: "Voucher VCHR-XXXX đã thêm vào ví!"
    else Không đủ điểm
        API->>DB: ROLLBACK
        API-->>Client: 422 Unprocessable Entity {message: "Không đủ điểm"}
        Client-->>Member: "Bạn cần thêm 50 điểm"
    end

    Note over Member, DB: === PHẦN 3: Dùng voucher khi đặt vé ===

    Member->>Client: Đang checkout đặt vé
    Client->>API: GET /loyalty/vouchers?status=ACTIVE
    API->>DB: SELECT vouchers WHERE user_id = ? AND status = ACTIVE AND expires_at > NOW()
    DB-->>API: [{voucherId, code, discountAmount, expiresAt}]
    API-->>Client: Danh sách voucher khả dụng
    
    Member->>Client: Chọn áp dụng voucher VCHR-XXXX
    Client->>API: POST /bookings/{bookingId}/apply-voucher {voucherId}
    
    API->>DB: SELECT vouchers WHERE id = ? AND user_id = ? AND status = ACTIVE FOR UPDATE
    
    alt Voucher hợp lệ
        API->>DB: UPDATE vouchers SET status = LOCKED (tạm khóa trong khi thanh toán)
        API->>DB: UPDATE bookings SET voucher_id = ?, discount_amount = 10000, final_amount = total - 10000
        API-->>Client: {finalAmount: originalAmount - 10000}
        Client-->>Member: "Giảm 10.000đ — Tổng: [finalAmount]"
        
        Note over Member, DB: Sau khi booking CONFIRMED
        API->>DB: UPDATE vouchers SET status = USED
        
        Note over Member, DB: Nếu payment FAILED hoặc EXPIRED
        API->>DB: UPDATE vouchers SET status = ACTIVE (unlock)
    else Voucher không hợp lệ / đã dùng / hết hạn
        API-->>Client: 422 {message: "Voucher không còn hiệu lực"}
        Client-->>Member: Thông báo lỗi
    end
```
