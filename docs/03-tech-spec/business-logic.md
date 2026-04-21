# Business Logic Rules — OMoTickBS

> Tài liệu này định nghĩa chính xác các quy tắc nghiệp vụ. Mọi implementation phải tuân thủ nghiêm ngặt. Thay đổi bất kỳ rule nào đều cần Change Request được sign-off.

---

## BL-001: Seat Hold Rules (Giữ Chỗ)

**Triển khai:** Redis `SETNX` + `EXPIRE`

### Quy tắc:

1. **Khởi tạo hold:** Khi user gọi `POST /bookings/hold`, với mỗi `seatId`:
   - Redis `SETNX seat:hold:{screeningId}:{seatId} {userId}` — atomic, nếu key đã tồn tại → fail
   - Nếu BẤT KỲ ghế nào fail → rollback TẤT CẢ keys đã set, trả `HTTP 409`

2. **TTL:** Sau khi tất cả ghế được hold thành công → `EXPIRE` tất cả keys = **900 giây (15 phút)**

3. **Giới hạn:** Tối đa **8 ghế** trên 1 booking. Vượt quá → `HTTP 422`

4. **Ghế COUPLE:** Phải hold theo cặp (2 ghế có `couple_pair_seat_id` trỏ nhau). Chọn lẻ 1 ghế trong cặp → `HTTP 422`

5. **Giải phóng hold:**
   - **Thành công:** Sau khi `booking.status = CONFIRMED` → Worker xóa Redis keys
   - **Thất bại thanh toán:** Sau webhook thất bại → Worker xóa Redis keys
   - **Timeout:** Scheduler job chạy mỗi 1 phút → tìm bookings `expires_at < NOW()` + `status = PENDING_PAYMENT` → expire booking → xóa Redis keys

6. **Chú ý quan trọng:** PostgreSQL `screening_seat_status` chỉ phản ánh `AVAILABLE` và `BOOKED`. Trạng thái `HELD` chỉ tồn tại trong Redis và được merge ở tầng Application khi query seat map.

---

## BL-002: KYB State Machine

```
                    [Nộp hồ sơ]
                        │
                        ▼
                    PENDING ◄─────────────┐
                   /       \              │ [Brand Admin nộp lại]
            [Approve]    [Reject]         │
                │              │          │
                ▼              ▼          │
           VERIFIED        REJECTED ──────┘
```

**Quy tắc:**

- `PENDING → VERIFIED`: Chỉ Super Admin. Kèm theo: `cinemas.status → ACTIVE`; Ghi AuditLog; Gửi email.
- `PENDING → REJECTED`: Chỉ Super Admin. **Bắt buộc** nhập `reason`. Ghi AuditLog; Gửi email.
- `REJECTED → PENDING`: Brand Admin nộp lại hồ sơ mới (tạo document record mới, không xóa record cũ).
- Không có transition từ `VERIFIED` về `PENDING` hoặc `REJECTED` (V1). Nếu cần thu hồi → thay đổi `cinemas.status = SUSPENDED` thay vì thao tác trên KYB document.

---

## BL-002A: Brand Registration State Machine

```
      [User submit form]
             │
             ▼
          PENDING
          /    \
 [Approve]      [Reject]
     │             │
     ▼             ▼
   ACTIVE      REJECTED
```

**Quy tắc:**

- `PENDING → ACTIVE`: chỉ Super Admin. Kèm theo:
  - Gán thêm role `BRAND_ADMIN` cho `owner_id`
  - Ghi audit log cho entity `BRAND`
  - Gửi thông báo cho người nộp hồ sơ
- `PENDING → REJECTED`: chỉ Super Admin. Bắt buộc có `reason`.
- `REJECTED`: hồ sơ đóng lại về mặt review. Người dùng muốn nộp lại thì tạo một lần gửi mới thay vì sửa trên hồ sơ cũ.
- Trong MVP không dùng `DRAFT` nhiều bước cho luồng đăng ký brand bên ngoài.

---

## BL-003: Cinema Status State Machine

```
            [KYB Approved]
                 │
         PENDING ──────────► ACTIVE
             │               │    │
             │        [Maintenance │  [Suspend]
             │           Request]  │
             │               ▼     ▼
             │         MAINTENANCE SUSPENDED
             │           │              │
             │     [Resolved]     [Reinstate]
             │           └──────────────┤
             │                          ▼
             └──────────────────────► ACTIVE
                                         │
                                    [Permanent]
                                         ▼
                                       CLOSED
```

**Quy tắc:**

- `PENDING → ACTIVE`: Chỉ sau khi KYB được Super Admin duyệt.
- `ACTIVE → MAINTENANCE`: CINEMA_MANAGER hoặc BRAND_ADMIN. Rạp tạm ngừng bán vé. Screenings đã đặt vé vẫn giữ nguyên.
- `MAINTENANCE → ACTIVE`: CINEMA_MANAGER hoặc BRAND_ADMIN. Rạp tiếp tục là thường.
- `ACTIVE → SUSPENDED`: Chỉ Super Admin (vi phạm điều khoản, tranh chấp pháp lý). Tất cả screenings tương lai bị `CANCELLED` tự động. Gửi email thông báo Brand Admin.
- `SUSPENDED → ACTIVE`: Chỉ Super Admin (sau khi giải quyết vấn đề).
- `ANY → CLOSED`: Chỉ Super Admin. Không thể reverse. Tất cả data vẫn giữ nguyên (không xóa).
- **Mọi thay đổi trạng thái phải ghi `cinema_status_action_logs`** với actor, lý do, và trạng thái trước/sau.

---

## BL-004: Movie Distribution Rules

### Quy tắc pipeline:

1. **Push (Admin → Platform):**
   - Chỉ Super Admin tạo phim. Phim có trạng thái `DRAFT` khi mới tạo.
   - Admin thay đổi `status = PUBLISHED` để phim hiển thị trong catalog cho Brand Admin.
   - Xóa phim: chỉ xóa mềm (`status = UNPUBLISHED`). Không xóa nếu có `brand_movies` liên kết.

2. **Pull (Brand Admin → Brand Catalog):**
   - Brand Admin chỉ pull phim có `status = PUBLISHED`.
   - Một phim có thể được pull bởi nhiều Brand (quan hệ N:N).
   - Unpull: chỉ được phép nếu phim chưa có `cinema_movies` liên kết.

3. **Assign (Brand Admin → Cinema):**
   - Chỉ được assign phim đã pull về brand catalog.
   - Cinema phải thuộc brand đó.
   - Cinema phải ở trạng thái `ACTIVE`.
   - Hủy assign: chỉ được nếu cinema chưa có `screenings` dùng phim đó.

4. **Schedule (Cinema Manager → Screening):**
   - Cinema Manager chỉ tạo lịch chiếu cho phim đã được assign cho cinema của mình.
   - Overlap check: `tstzrange(start_time, end_time)` không được giao với screening khác trong cùng phòng (enforce bằng `EXCLUDE USING gist`).
   - `end_time = start_time + movie.duration_minutes + 15 phút` (buffer dọn dẹp phòng).

---

## BL-005: Pricing Rules

### Công thức tính giá vé:

```
seat_price = seat_type.base_price
           × (1 - event_discount%)       -- Nếu có event discount theo %
           - event_discount_fixed          -- Nếu có event discount cố định
           ≥ 0 (giá không âm)
```

**Quy tắc:**

- Giá cơ bản lấy từ `seat_types.base_price` của cinema đó.
- Nếu `screenings.base_price_override IS NOT NULL` → dùng override thay vì `seat_types.base_price`.
- Event discount được áp dụng tự động nếu thời điểm booking nằm trong `cinema_events.valid_from` và `valid_until`.
- Nếu nhiều event active cùng lúc → **áp dụng event cho DISCOUNT LỚN NHẤT** (tính theo giá trị tiền thực tế được giảm).
- Sau khi tính event discount → tổng tiền được áp dụng voucher (nếu có): `final_amount = subtotal_after_event - voucher_discount`.
- **`final_amount` không bao giờ âm** (min = 0, nhưng thực tế không có vé miễn phí hoàn toàn ở V1).

---

## BL-006: Discount Stacking (Xếp chồng Giảm giá)

**Thứ tự áp dụng:**

```
1. Event Discount (từ cinema_events) → áp dụng lên từng ghế
   ↓
2. Voucher Discount (từ vouchers) → áp dụng lên tổng booking
   ↓
Final Amount = max(0, (total_seats_after_event) - voucher_discount)
```

**Quy tắc:**

- **Chỉ 1 voucher** được áp dụng trên 1 booking tại 1 thời điểm.
- Event discount và voucher **có thể cộng dồn** (stacking được phép).
- Voucher loại `LOYALTY_REDEEM` chỉ dành cho user đăng nhập.
- Không có loại discount nào có thể làm `final_amount < 0`.
- Điểm loyalty được tính trên `final_amount` (sau tất cả discount).

---

## BL-007: Loyalty Points

**Tích điểm:**
```
earned_points = floor(final_amount / 10000)
-- Ví dụ: final_amount = 135.000 VNĐ → earned_points = 13
-- Ví dụ: final_amount = 9.999 VNĐ → earned_points = 0
```

**Quy tắc tích điểm:**
- Chỉ tích điểm cho **Member đã đăng nhập** (booking có `user_id IS NOT NULL`).
- Điểm được cộng **SAU KHI** booking chuyển sang `CONFIRMED`.
- Nếu booking bị cancel/expired → điểm **không** được cộng.
- Không tích điểm hồi tố (không tính lại điểm cho các booking cũ).

**Đổi điểm:**
- 1 voucher = 100 điểm = giảm 10.000 VNĐ
- 2 voucher = 200 điểm = giảm 20.000 VNĐ (đổi từng voucher riêng lẻ, không batch)
- Điểm tối thiểu để đổi: **100 điểm**
- Voucher từ đổi điểm: loại `LOYALTY_REDEEM`, hạn dùng **30 ngày** từ ngày đổi.
- Điểm bị trừ **ngay lập tức** khi đổi voucher thành công (không pending).

---

## BL-008: Guest Booking Rules

**Yêu cầu tối thiểu:**

- `guest_email`: format email hợp lệ, độ dài ≤ 100 ký tự
- `guest_phone`: số điện thoại Việt Nam hợp lệ (regex: `^(0|\+84)[3-9][0-9]{8}$`)
- `guest_name`: 2–100 ký tự, không chứa ký tự đặc biệt nguy hiểm

**Quy tắc email:**
- Nếu `guest_email` khớp với email của 1 Member đã đăng ký → **vẫn xử lý là Guest booking** (không tự động gán user_id). Email vé vẫn gửi bình thường.
- **Không tích điểm** cho Guest booking, kể cả khi email khớp với Member.

**Vé QR Code:**
- QR code encode: `{bookingId}:{screeningId}:{timestamp}`
- Format email vé: HTML template, đính kèm QR image (upload Cloudinary), tên phim, tên rạp, ngày giờ chiếu, ghế số, tổng tiền.
- Gửi qua **Resend** API sau khi `booking.status = CONFIRMED`.
- Thời gian gửi tối đa: **30 giây** sau khi nhận webhook.

---

## BL-009: Booking Cancellation Policy (V1)

> **V1: Không hỗ trợ hủy vé sau khi booking ở trạng thái `CONFIRMED`.**

**Rationale:** Tránh phức tạp hóa luồng hoàn tiền qua 3 payment gateways khác nhau trong V1. Cần thỏa thuận với từng gateway về refund policy trước.

**Trạng thái có thể "cancel":**
- `PENDING_PAYMENT` → user có thể bỏ qua (seat hold sẽ tự expire sau 15 phút, không có API cancel explicit).

**Scope V2:** Hỗ trợ hủy vé với điều kiện ≥ 2 giờ trước suất chiếu, hoàn tiền trong vòng 7 ngày làm việc.

---

## BL-010: Payment Timeout & Idempotency

**Timeout:**
- Payment window = 15 phút (đồng bộ với seat hold TTL).
- Scheduler job: chạy mỗi 1 phút, xử lý hàng loạt (batch update).
- Sau khi expire: `booking.status = EXPIRED`; tất cả seat hold trong Redis bị xóa; ghế trở về `AVAILABLE`.

**Idempotency:**
- `payment_transactions.idempotency_key = bookingId` — mỗi booking chỉ có 1 `INITIATED` transaction với gateway cụ thể.
- Webhook handler kiểm tra `payment_events` trước khi xử lý: nếu `gateway_transaction_id` đã tồn tại → trả `200 OK` ngay, **không xử lý lại**.
- Webhook failure retry của gateway → được xử lý idempotent.

**Double-payment prevention:**
- Nếu `booking.status = CONFIRMED` → webhook thứ hai với cùng `bookingId` sẽ bị ignore (idempotent check theo `gateway_transaction_id`).
- Không cho phép tạo payment mới cho booking đã `CONFIRMED` hoặc `EXPIRED`.

---

## Bảng tóm tắt Business Rules

| Rule | ID | Ảnh hưởng | Priority |
|---|---|---|---|
| Seat Hold Redis TTL 15 phút | BL-001 | Booking, Screening, Redis | CRITICAL |
| KYB State Machine | BL-002 | Cinema, KYB, RBAC | CRITICAL |
| Cinema Status Machine | BL-003 | Cinema, Screening, Notification | HIGH |
| Movie Distribution Pipeline | BL-004 | Movie, Brand, Cinema, Screening | CRITICAL |
| Pricing Formula | BL-005 | Booking, Payment, Event | HIGH |
| Discount Stacking | BL-006 | Booking, Voucher, Event | HIGH |
| Loyalty Points (1pt/10k VNĐ) | BL-007 | Loyalty, Booking | MEDIUM |
| Guest Booking Requirements | BL-008 | Booking, Notification | HIGH |
| No Cancellation V1 | BL-009 | Booking, Payment | MEDIUM |
| Payment Idempotency | BL-010 | Payment, Booking, Webhook | CRITICAL |
