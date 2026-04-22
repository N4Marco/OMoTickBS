# Edge Cases — OMoTickBS

> Mỗi edge case có: **Mô tả tình huống**, **Nguyên nhân**, **Hành vi hệ thống mong muốn**, **Cách xử lý kỹ thuật**, **Test Case reference**.

---

## EC-001: Concurrent Seat Selection (Race Condition)

**Tình huống:** 2 user A và B cùng chọn ghế E5 trong suất chiếu X vào cùng thời điểm.

**Nguyên nhân:** Seat map được hiển thị là snapshot tại thời điểm load — ghế có thể trở nên held trong khoảng thời gian giữa lúc user nhìn thấy "trống" và lúc user click "Đặt ghế".

**Hành vi mong muốn:**
- User A nhận được seat hold thành công
- User B nhận được `HTTP 409 ERR_SEAT_ALREADY_HELD` với thông báo rõ ràng
- User B được redirect lại trang chọn ghế với seat map cập nhật (ghế E5 hiển thị màu vàng = đang được giữ)

**Cách xử lý kỹ thuật:**
- Redis `SETNX` là atomic — đảm bảo only one winner
- Nếu user B đang hold một số ghế khác cùng batch với E5 → rollback TẤT CẢ bằng Redis `DEL` trước khi trả 409
- Frontend: sau khi nhận 409, tự động refresh seat map

**Business rule ref:** BL-001  
**Test case ref:** TC-001, TC-002

---

## EC-002: Payment Webhook Delayed or Duplicated

**Tình huống A — Delayed (Race Condition):** Payment thực sự thành công ở gateway nhưng webhook đến sau khi seat hold Redis TTL đã hết.

**Tình huống B — Duplicate:** Gateway gửi cùng 1 webhook 2 lần do retry policy.

**Hành vi mong muốn:**

*Tình huống A — Webhook là nguồn sự thật (Source of Truth):*
- Seat hold Redis key đã hết → ghế trên Redis coi như AVAILABLE
- Khi nhận webhook thành công **hợp lệ (chữ ký OK, idempotency chưa xử lý)**:
  - **Vẫn CONFIRM booking** dù TTL đã qua — webhook là nguồn sự thật duy nhất
  - Tái tạo trạng thái ghế: UPDATE `screening_seat_status` → BOOKED trong transaction
  - INSERT `audit_alert_logs` (type=WEBHOOK_AFTER_TTL) để kế toán đối soát
  - Gửi vé QR qua email bình thường
- **Không** reject booking hoặc hoàn tiền tự động — tình huống này hợp lệ

*Tình huống B:*
- Webhook handler kiểm tra `payment_events` theo `gateway_transaction_id`
- Nếu đã xử lý rồi → trả `200 OK` ngay, KHÔNG xử lý lại
- Booking không bị confirm thêm lần nữa

**Cách xử lý kỹ thuật:**
- Idempotency key check: `SELECT FROM payment_events WHERE gateway_transaction_id = ?`
- Tình huống A: Không check `expires_at` trước khi xử lý webhook — chỉ check idempotency + chữ ký
- Tái tạo ghế BOOKED: `UPDATE screening_seat_status SET status = 'BOOKED' WHERE screening_id = ? AND seat_id IN (?)`
- `audit_alert_logs.alert_type = 'WEBHOOK_AFTER_TTL'`, `resolved = false` cho team kế toán

**Business rule ref:** BL-010  
**Test case ref:** TC-005, TC-006

---

## EC-003: Orphan Booking (Payment Never Initiated)

**Tình huống:** User hoàn thành seat hold nhưng đóng tab hoặc crash trước khi gọi `POST /payments/initiate`.

**Hành vi mong muốn:**
- Booking nằm ở `PENDING_PAYMENT` suốt 15 phút
- Scheduler job phát hiện `expires_at < NOW()` → expire booking → release seat hold
- Không có side effect nào (không charge user, không gửi email)

**Cách xử lý kỹ thuật:**
- Scheduler `@Scheduled(fixedDelay = 60000)` — chạy mỗi 1 phút
- Batch query: `WHERE status = 'PENDING_PAYMENT' AND expires_at < NOW()`
- Không có cleanup cần thiết ngoài việc expire booking và release Redis keys

**Business rule ref:** BL-001, BL-010  
**Test case ref:** TC-007

---

## EC-004: KYB Rejected — Brand Tries to Re-submit

**Tình huống:** Hồ sơ KYB của Galaxy Quang Trung bị từ chối. Brand Admin muốn nộp lại sau khi sửa tài liệu.

**Hành vi mong muốn:**
- Brand Admin có thể upload hồ sơ mới (không cần xóa hồ sơ cũ)
- Tạo `cinema_verification_documents` record mới với `status = PENDING`
- Record cũ với `status = REJECTED` được giữ nguyên (audit trail)
- Cinema vẫn ở `status = PENDING` (không thay đổi)
- Super Admin thấy hồ sơ mới trong queue

**Ràng buộc:**
- Không giới hạn số lần nộp lại trong V1
- V2 có thể thêm rate limiting (ví dụ: chờ 24h trước khi nộp lại)

**Business rule ref:** BL-002  
**Test case ref:** TC-013

---

## EC-005: Brand Admin Deactivates Cinema with Future Screenings

**Tình huống:** Brand Admin muốn đưa rạp Galaxy Quang Trung vào `MAINTENANCE` trong khi rạp đang có 20 suất chiếu trong tuần tới với tổng cộng 200 vé đã đặt.

**Hành vi mong muốn:**
- Hệ thống **cảnh báo** Brand Admin: "Có X suất chiếu tương lai và Y vé đã đặt sẽ bị ảnh hưởng"
- Brand Admin phải **xác nhận** (confirm dialog, gõ tên cinema) trước khi thực hiện
- Sau khi confirm: Cinema → `MAINTENANCE`; Các screenings tương lai → `CANCELLED`
- **Không tự động hoàn tiền** (V1). Ghi danh sách booking bị ảnh hưởng vào audit log
- Gửi email thông báo đến Super Admin để investigate

**Điều không làm:**
- Không tự động cancel bookings đã `CONFIRMED` trong silent mode
- Không xóa lịch sử

**Business rule ref:** BL-003  
**Test case ref:** TC-015

---

## EC-006: Movie Removed from Platform after Screenings Scheduled

**Tình huống:** Super Admin unpublish phim "Avengers X" sau khi nhiều cinema đã lên lịch chiếu.

**Hành vi mong muốn:**
- Phim bị `status = UNPUBLISHED` → không hiển thị cho Brand Admin mới pull
- **CÁC SCREENING ĐÃ TẠO VẪN GIỮ NGUYÊN** — không tự động cancel
- Phim vẫn hiển thị trên trang booking cho các suất chiếu đã có (soft-hide trong catalog nhưng vẫn accessible qua direct link)
- Nếu Admin muốn cancel tất cả screenings → cần thực hiện thủ công hoặc qua separate API

**Ràng buộc API:**
- `DELETE /admin/movies/{movieId}` → trả `HTTP 409` nếu có `brand_movies` hoặc `screenings` đang active
- Admin phải unpublish trước, sau đó xử lý thủ công các screenings liên quan

**Business rule ref:** BL-004  
**Test case ref:** TC-016

---

## EC-007: Loyalty Points Redemption with Insufficient Points

**Tình huống:** Member có 80 điểm nhưng cố gắng đổi 100 điểm.

**Hành vi mong muốn:**
- API trả `HTTP 422 ERR_INSUFFICIENT_POINTS`
- Response body: `{currentPoints: 80, requiredPoints: 100, shortfall: 20}`
- Frontend hiển thị: "Bạn cần thêm 20 điểm để đổi voucher 10.000đ"

**Cách xử lý kỹ thuật:**
- Read-check trong transaction `SELECT ... FOR UPDATE` trước khi deduct
- Không có race condition vì điểm chỉ được cộng/trừ trong serialized transactions

**Business rule ref:** BL-007  
**Test case ref:** TC-031

---

## EC-008: Concurrent Voucher Usage (Same User, 2 Sessions)

**Tình huống:** Member mở 2 tab trình duyệt, cùng áp dụng voucher VCHR-ABCD vào 2 booking khác nhau đồng thời.

**Hành vi mong muốn:**
- Tab A apply voucher → `voucher.status = LOCKED`
- Tab B apply cùng voucher → `HTTP 409 ERR_VOUCHER_INVALID`
- Chỉ 1 trong 2 booking được apply voucher
- Khi Tab A hoàn thành booking `CONFIRMED` → `voucher.status = USED` → vĩnh viễn dùng rồi
- Khi Tab A payment failed / expired → `voucher.status = ACTIVE` (unlock) → Tab B hoặc user có thể thử lại

**Cách xử lý kỹ thuật:**
- `SELECT ... FOR UPDATE` khi apply voucher để prevent concurrent lock
- Status transition: `ACTIVE → LOCKED` (atomic update, chỉ thành công nếu current status = ACTIVE)
- Rollback LOCKED → ACTIVE nếu booking failed/expired

**Business rule ref:** BL-006  
**Test case ref:** TC-035

---

## EC-009: Guest Email Matches Registered Member

**Tình huống:** Minh Trí (user có tài khoản member với email `mintri@gmail.com`) lần này đặt vé mà không đăng nhập, nhập email `mintri@gmail.com`.

**Hành vi mong muốn:**
- Hệ thống xử lý **như Guest booking bình thường** — không tự động link với member account
- **Không tích điểm** (V1 policy — cần đăng nhập để tích điểm)
- Email vé vẫn được gửi đến `mintri@gmail.com`
- Không raise error, không block
- Optionally: Trong email vé, có thể thêm CTA "Đăng nhập để xem lịch sử và tích điểm" (nice-to-have V1)

**Ràng buộc bảo mật:**
- Không expose thông tin "email này đã có tài khoản" trong response (tránh user enumeration)

**Business rule ref:** BL-008  
**Test case ref:** TC-041

---

## EC-010: Room Overlap Detection

**Tình huống:** Cinema Manager tạo suất chiếu lúc 18:00 cho phòng 1 (phim 2h), sau đó tạo thêm suất chiếu lúc 19:30 cũng cho phòng 1.

**Hành vi mong muốn:**
- Suất 19:30 overlap với suất 18:00 → 20:15 (18:00 + 120min + 15min buffer)
- API trả `HTTP 409 ERR_ROOM_CONFLICT`
- Response body: `{conflictingScreeningId, conflictingStartTime, conflictingEndTime}`
- Frontend hiển thị: "Phòng 1 đang có lịch chiếu từ 18:00 đến 20:15. Vui lòng chọn giờ khác."

**Cách xử lý kỹ thuật:**
- PostgreSQL `EXCLUDE USING gist` constraint trên `screenings` table (enforce ở DB level — không thể bypass qua code)
- Application layer check trước DB insert để trả response thân thiện hơn error constraint raw

**Business rule ref:** BL-004  
**Test case ref:** TC-019

---

## EC-011: User Submit Brand Registration Without Accepting Terms

**Tình huống:** User đã điền đủ thông tin Brand và tải tài liệu nhưng chưa tick vào ô xác nhận điều khoản.

**Hành vi mong muốn:**
- Nút `Submit` bị disabled hoặc API trả `HTTP 422 ERR_VALIDATION`
- Hiển thị thông báo rõ: "Bạn cần xác nhận đã đọc và đồng ý điều khoản"
- Không tạo bản ghi Brand `PENDING`

**Cách xử lý kỹ thuật:**
- Frontend chặn submit ở lớp form validation
- Backend vẫn kiểm tra `acceptedTerms = true` để tránh bypass client

**Business rule ref:** BL-002A  
**Test case ref:** TC-051

---

## EC-012: User Gửi Trùng Hồ Sơ Brand Khi Đang Chờ Duyệt

**Tình huống:** User đã có 1 hồ sơ Brand `PENDING` nhưng tiếp tục bấm `Đăng ký Brand` và submit lần nữa.

**Hành vi mong muốn:**
- Hệ thống không tạo thêm hồ sơ mới
- Điều hướng user sang màn hình trạng thái hồ sơ hiện tại
- Hiển thị thông báo: "Bạn đã có hồ sơ đang chờ duyệt"

**Cách xử lý kỹ thuật:**
- Trước khi tạo hồ sơ mới, backend kiểm tra theo `owner_id` còn hồ sơ `PENDING` hay không
- Trả `HTTP 409` với metadata của hồ sơ hiện tại để frontend redirect

**Business rule ref:** BL-002A  
**Test case ref:** TC-052

---

## EC-013: Vi Phạm Quy Tắc Chừa Ghế Đơn Lẻ (Seat Blocking Rule)

**Tình huống:** Khách chọn ghế E4 và E6, bỏ trống E5 ở giữa — vi phạm `BLOCK_SINGLE_SEAT_IN_MIDDLE`. Hoặc chọn ghế A1 để trống A2 trong khi A1 là đầu hàng — vi phạm `BLOCK_SINGLE_SEAT_AT_EDGE`.

**Hành vi mong muốn:**
- Backend validate khi `POST /bookings/hold`
- HTTP 422 `ERR_SEAT_RULE_VIOLATION`, body:
  ```json
  { "violatingSeatIds": ["E5"], "ruleViolated": "BLOCK_SINGLE_SEAT_IN_MIDDLE" }
  ```
- Frontend highlight ghế vi phạm màu cam (⚠), hiển thị inline error, user phải chọn lại
- Không trừ quota, không lock ghế

**Ngoại lệ — quy tắc được bỏ qua nếu:**
- Tỉ lệ ghế trống < `IGNORE_BLOCK_WHEN_OCCUPANCY_LESS_THAN` %
- Còn < `IGNORE_RULE_BEFORE_SHOWTIME_MINUTES` phút trước giờ chiếu
- Loại ghế nằm trong `SEAT_TYPE_ROW_EXEMPT` của brand config

**Business rule ref:** BL-011  
**Test case ref:** TC-013

---

## EC-014: Guest Access Token Hết Hạn

**Tình huống:** Khách đặt vé không đăng nhập, nhận link tra cứu vé qua email (Guest Access Token). Đóng trang rồi mở lại sau >15 phút — token hết hạn.

**Hành vi mong muốn:**
- Redirect đến trang "Tra cứu vé" với form nhập email
- Gửi OTP đến email khách (OTP hết hạn sau 5 phút)
- UI hiển thị countdown 60s trước khi cho phép "Gửi lại OTP"
- Sau khi nhập OTP đúng → hiển thị danh sách booking
- OTP sai 5 lần liên tiếp → block thêm 15 phút

**Cách xử lý kỹ thuật:**
- Middleware kiểm tra `guestToken` trong header: verify JWT, check Redis key còn tồn tại
- Nếu expired/missing → trả 401 `ERR_GUEST_ACCESS_EXPIRED`
- `POST /auth/guest-otp` → tạo OTP 6 số, lưu Redis key `otp:{email}` TTL 5 phút
- `POST /auth/guest-otp/verify` → verify OTP, trả short-lived guest session token (15 phút)

**Business rule ref:** BL-012  
**Test case ref:** TC-014

---

## EC-015: Duplicate Check-in (Anti-Fraud)

**Tình huống:** Khách photocopy QR code. Nhân viên thứ 2 quét QR tại cổng kiểm soát sau khi vé đã được check-in bởi nhân viên thứ 1.

**Hành vi mong muốn:**
- HTTP 409 `ERR_ALREADY_CHECKED_IN`, body:
  ```json
  { "checkedInAt": "2025-06-15T19:32:00Z", "checkedInBy": "Nguyễn Văn A (Staff ID: S-042)" }
  ```
- UI hiển thị cảnh báo đỏ với thời gian và tên nhân viên đã check-in
- Không cập nhật bất kỳ trường nào, không phát vé

**Cách xử lý kỹ thuật:**
- `POST /bookings/{id}/check-in` → `SELECT status, checked_in_at, checked_in_by FROM bookings WHERE booking_id = ?`
- Nếu `status = CHECKED_IN` → trả 409 ngay, không update
- `checked_in_by` JOIN `users` để lấy tên nhân viên cho response
- RBAC: Chỉ `TICKET_STAFF` có scope cinema tương ứng mới được gọi endpoint này

**Business rule ref:** BL-013  
**Test case ref:** TC-015

---

## EC-016: Máy In Hỏng Trong Quá Trình Check-in

**Tình huống:** Nhân viên quét QR thành công, hệ thống ghi `CHECKED_IN`, nhưng máy in hết giấy hoặc kẹt giấy — lệnh in thất bại.

**Hành vi mong muốn:**
- Check-in **vẫn ghi nhận thành công** — `CHECKED_IN`, `checked_in_at`, `checked_in_by` được persist
- Response HTTP 200 nhưng body phân biệt:
  ```json
  { "checkInSuccess": true, "printStatus": "ERROR", "printMessage": "Máy in không phản hồi" }
  ```
- UI hiển thị badge "✓ Đã check-in" (xanh lá) + warning "Lỗi in vé" + nút **"In lại"**
- Nút "In lại" gọi `POST /bookings/{id}/reprint` → chỉ gửi lại lệnh in, **không** thay đổi booking status

**Cách xử lý kỹ thuật:**
- Print service là sidecar/adapter riêng biệt; lỗi print không roll back transaction check-in
- `POST /bookings/{id}/reprint` yêu cầu `status = CHECKED_IN`, nếu không trả 422
- Idempotent — có thể gọi nhiều lần

**Business rule ref:** BL-014  
**Test case ref:** TC-016

---

## EC-017: KYB Duyệt Từng Phần (Partial Approval / INFRA_READY)

**Tình huống:** Cinema nộp KYB nhưng thiếu Giấy phép PCCC. Super Admin muốn cho phép Brand Admin cấu hình hạ tầng trước mà không mở bán vé.

**Hành vi mong muốn:**
- Super Admin chọn "Duyệt từng phần" → nhập `conditionsNote` ("Còn thiếu Giấy phép PCCC…")
- Cinema status → `INFRA_READY`; Brand Admin vào được UC-026 (cấu hình phòng, suất chiếu) nhưng `POST /screenings/{id}/publish` bị chặn 403 `ERR_CINEMA_NOT_VERIFIED`
- Brand Admin nộp bổ sung → hệ thống tạo `cinema_documents` mới với `submission_version` tăng thêm 1 → status quay về `PENDING`
- Super Admin duyệt toàn phần → `VERIFIED` → Cinema → `ACTIVE` — được mở bán vé

**Cách xử lý kỹ thuật:**
- `PATCH /admin/kyb/{cinemaId}/conditional-approve` body: `{conditionsNote}` → update `cinema_documents.conditions_note`, Cinema status → `INFRA_READY`
- Guard `@RequireCinemaStatus(ACTIVE)` trên `publishScreening` endpoint
- `cinema_documents.submission_version` tăng khi Brand Admin submit lại, không ghi đè bản cũ

**Business rule ref:** BL-015 (UC-027 partial approval)  
**Test case ref:** TC-017

---

## Bảng tổng hợp Edge Cases

| EC | Tình huống | Ưu tiên | Cách xử lý |
|---|---|---|---|
| EC-001 | Concurrent seat selection | CRITICAL | Redis SETNX atomic |
| EC-002 | Webhook delayed/duplicate | CRITICAL | Idempotency + audit_alert_log; webhook là source of truth |
| EC-003 | Orphan booking (no payment) | HIGH | Scheduler cleanup |
| EC-004 | KYB re-submit | HIGH | New document record + submission_version |
| EC-005 | Cinema deactivated with future screenings | HIGH | Warning + confirm dialog |
| EC-006 | Movie removed post-scheduling | MEDIUM | No auto-cancel, manual |
| EC-007 | Insufficient loyalty points | MEDIUM | Pre-check with shortfall info |
| EC-008 | Concurrent voucher use | HIGH | SELECT FOR UPDATE + LOCKED status |
| EC-009 | Guest uses member email | MEDIUM | Treat as guest, no point accrual |
| EC-010 | Room schedule overlap | HIGH | DB EXCLUDE constraint |
| EC-011 | Submit brand without accepting terms | HIGH | FE + BE validation |
| EC-012 | Duplicate pending brand registration | HIGH | Owner-level pending check |
| EC-013 | Seat blocking rule violation | HIGH | HTTP 422 + violatingSeatIds highlight |
| EC-014 | Guest Access Token expired | MEDIUM | OTP flow via email |
| EC-015 | Duplicate check-in (anti-fraud) | CRITICAL | HTTP 409 + staff info |
| EC-016 | Printer failure during check-in | HIGH | Check-in persisted, reprint endpoint |
| EC-017 | KYB partial approval (INFRA_READY) | HIGH | Conditional approval + re-submit flow |
