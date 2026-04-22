# API Specification — OMoTickBS

> Base URL: `/api/v1`  
> **Cách implement:** `server.servlet.context-path=/api/v1` trong `application.properties`. Controllers chỉ khai báo path ngắn (ví dụ: `@RequestMapping("auth")`), không lặp lại prefix.  
> Tất cả endpoints trả về JSON với format chuẩn:
> ```json
> { "success": true, "data": {...}, "message": "OK" }
> { "success": false, "error": { "code": "ERR_CODE", "message": "..." } }
> ```
> Authentication: `Authorization: Bearer <JWT>` (trừ các endpoint public)  
> RBAC: `[PUBLIC]` = không cần auth, `[MEMBER]` = user đăng nhập, `[CINEMA]` = CINEMA_MANAGER, `[BRAND]` = BRAND_ADMIN, `[ADMIN]` = SUPER_ADMIN, `[STAFF]` = TICKET_STAFF (scoped to 1 Cinema)

> **Token Strategy — Refresh Token Cookie Only:**  
> `accessToken` trả về trong response body (thời hạn ngắn: 15 phút).  
> `refreshToken` **không** trả về trong body — backend set qua `Set-Cookie: refresh_token=...; HttpOnly; Secure; SameSite=Lax; Path=/api/v1/auth/refresh` (thời hạn: 7 ngày).  
> Frontend gọi mọi API với `withCredentials: true` để cookie tự động được đính kèm.  
> Lợi ích: JavaScript không thể đọc refresh token → chống XSS đánh cắp token.

---

## 1. Auth (`/auth`)

| Method | Path | Auth | Mô tả | Request Body | Response |
|---|---|---|---|---|---|
| POST | `/auth/register` | PUBLIC | Đăng ký tài khoản member | `{fullName, email, phone, password}` | `{userId, email}` |
| POST | `/auth/login` | PUBLIC | Đăng nhập | `{email, password}` | `{accessToken, refreshToken, user}` |
| POST | `/auth/login` | PUBLIC | Đăng nhập | `{email, password}` | `{accessToken, user}` + `Set-Cookie: refresh_token` (HttpOnly) |
| POST | `/auth/refresh` | PUBLIC | Làm mới access token — refresh token tự động gửi qua cookie, không cần body | `—` | `{accessToken}` |
| POST | `/auth/logout` | MEMBER | Đăng xuất — server blacklist access token + xóa cookie | `—` | `{message}` + `Set-Cookie: refresh_token=; Max-Age=0` |
| POST | `/auth/forgot-password` | PUBLIC | Gửi email quên mật khẩu | `{email}` | `{message}` |
| POST | `/auth/reset-password` | PUBLIC | Đặt lại mật khẩu | `{token, newPassword}` | `{message}` |
| GET | `/auth/verify-email` | PUBLIC | Xác minh email sau đăng ký | `?token=...` | Redirect |
| POST | `/auth/guest-otp` | PUBLIC | Gửi OTP vào email để tra cứu lịch sử vé khách vãng lai | `{email}` | `{message, expiresIn: 300}` |
| POST | `/auth/guest-otp/verify` | PUBLIC | Xác minh OTP, trả về guest session token (15 phút) | `{email, otp}` | `{guestToken}` |

---

## 2. Users (`/users`)

| Method | Path | Auth | Mô tả | Request Body | Response |
|---|---|---|---|---|---|
| GET | `/users/me` | MEMBER | Xem profile cá nhân | — | `{userId, fullName, email, phone, ...}` |
| PATCH | `/users/me` | MEMBER | Cập nhật profile | `{fullName?, phone?}` | `{user}` |
| PATCH | `/users/me/password` | MEMBER | Đổi mật khẩu | `{currentPassword, newPassword}` | `{message}` |
| GET | `/admin/users` | ADMIN | Danh sách tất cả users (paginated) | `?page&size&q` | `{users[], total}` |
| GET | `/admin/users/{userId}` | ADMIN | Chi tiết 1 user | — | `{user}` |
| PATCH | `/admin/users/{userId}/status` | ADMIN | Khóa / mở khóa user | `{isActive: bool}` | `{user}` |

---

## 3. Brands (`/brands`)

### 3.1 Brand Registration (UC-020)

| Method | Path | Auth | Mô tả | Request Body | Response |
|---|---|---|---|---|---|
| POST | `/brands/registrations` | MEMBER | Tạo hồ sơ đăng ký Brand từ một form duy nhất. `owner_id` lấy từ JWT hiện tại. | `{brandInfo, attachments[], acceptedTerms: true}` | `{brandId, status: PENDING, submittedAt}` |
| GET | `/brands/registrations/me` | MEMBER | Xem hồ sơ brand gần nhất của user hiện tại. | — | `{brandId, status, submittedAt, reviewReason?}` |

### 3.2 Brand Management

| Method | Path | Auth | Mô tả | Request Body | Response |
|---|---|---|---|---|---|
| GET | `/brands/{brandId}` | BRAND | Thông tin brand của mình | — | `{brand}` |
| PATCH | `/brands/{brandId}` | BRAND | Cập nhật thông tin brand | `{name?, logoUrl?, description?}` | `{brand}` |
| GET | `/brands/{brandId}/dashboard` | BRAND | Số liệu tổng quan của brand trong MVP | `?from&to` | `{totalRevenue, cinemasCount, activeMoviesCount, cinemas[]}` |
| GET | `/brands/{brandId}/cinemas` | BRAND | Danh sách cinema thuộc brand | `?status` | `{cinemas[]}` |
| GET | `/brands/{brandId}/movies` | BRAND | Danh mục phim đã pull | `?page&size` | `{movies[], total}` |
| POST | `/brands/{brandId}/movies/{movieId}/pull` | BRAND | Pull phim về danh mục brand | — | `{brandMovieId}` |
| DELETE | `/brands/{brandId}/movies/{movieId}` | BRAND | Unpull phim (nếu chưa có screening) | — | `{message}` |
| POST | `/brands/{brandId}/cinemas/{cinemaId}/movies/{movieId}` | BRAND | Phân bổ phim cho 1 cinema | — | `{cinemaMovieId}` |
| DELETE | `/brands/{brandId}/cinemas/{cinemaId}/movies/{movieId}` | BRAND | Hủy phân bổ phim (nếu chưa có screening) | — | `{message}` |

### 3.3 Brand Review (UC-035)

| Method | Path | Auth | Mô tả | Request Body | Response |
|---|---|---|---|---|---|
| GET | `/admin/brands` | ADMIN | Danh sách brand theo trạng thái | `?status&page` | `{brands[], total}` |
| GET | `/admin/brands/{brandId}` | ADMIN | Chi tiết hồ sơ brand cần review | — | `{brand, brandInfo, attachments[], acceptedTerms, owner}` |
| PATCH | `/admin/brands/{brandId}/approve` | ADMIN | Duyệt brand → `ACTIVE`; gán scope `BRAND_ADMIN` cho `owner_id`. | — | `{brand, message}` |
| PATCH | `/admin/brands/{brandId}/reject` | ADMIN | Từ chối brand. | `{reason}` | `{message}` |

---

## 4. Cinemas (`/cinemas`)

| Method | Path | Auth | Mô tả | Request Body | Response |
|---|---|---|---|---|---|
| GET | `/cinemas` | PUBLIC | Danh sách cinema đang ACTIVE | `?province&brandId&page` | `{cinemas[], total}` |
| GET | `/cinemas/{cinemaId}` | PUBLIC | Chi tiết cinema | — | `{cinema}` |
| POST | `/brands/{brandId}/cinemas` | BRAND | Tạo cinema chi nhánh mới (+ KYB) | multipart/form-data | `{cinemaId, status: PENDING}` |
| PATCH | `/cinemas/{cinemaId}` | BRAND/CINEMA | Cập nhật thông tin cinema | `{name?, address?, ...}` | `{cinema}` |

### 4.1 KYB

| Method | Path | Auth | Mô tả | Request Body | Response |
|---|---|---|---|---|---|
| GET | `/admin/kyb` | ADMIN | Queue hồ sơ KYB pending | `?status&page` | `{submissions[], total}` |
| GET | `/admin/kyb/{documentId}` | ADMIN | Chi tiết hồ sơ + media URLs | — | `{document, mediaUrls[]}` |
| PATCH | `/admin/kyb/{documentId}/approve` | ADMIN | Duyệt hồ sơ toàn phần → Cinema ACTIVE | — | `{message, cinemaStatus: ACTIVE}` |
| PATCH | `/admin/kyb/{documentId}/reject` | ADMIN | Từ chối hồ sơ | `{reason}` | `{message}` |
| PATCH | `/admin/kyb/{cinemaId}/conditional-approve` | ADMIN | Duyệt từng phần — Cinema vào INFRA_READY, có thể cấu hình hạ tầng nhưng chưa bán vé | `{conditionsNote}` | `{message, cinemaStatus: INFRA_READY}` |
| GET | `/brands/{brandId}/kyb` | BRAND | Xem trạng thái KYB của các cinema | — | `{submissions[]}` |

---

## 5. Movies (`/movies`)

| Method | Path | Auth | Mô tả | Request Body | Response |
|---|---|---|---|---|---|
| GET | `/movies` | PUBLIC | Tìm kiếm / danh sách phim đang published | `?q&genreId&province&date&page` | `{movies[], total}` |
| GET | `/movies/{movieId}` | PUBLIC | Chi tiết phim + screenings | `?cinemaId&date` | `{movie, screenings[]}` |
| GET | `/movies/catalog` | PUBLIC | Toàn bộ catalog của nền tảng (cho Brand Admin) | `?status&page` | `{movies[], total}` |
| POST | `/admin/movies` | ADMIN | Tạo phim mới | `{title, genres[], duration, ageRating, description, posterUrl, trailerUrl}` | `{movie}` |
| PATCH | `/admin/movies/{movieId}` | ADMIN | Cập nhật phim | partial body | `{movie}` |
| PATCH | `/admin/movies/{movieId}/status` | ADMIN | Publish / Unpublish phim | `{status}` | `{movie}` |
| DELETE | `/admin/movies/{movieId}` | ADMIN | Xóa mềm phim (nếu chưa có screening) | — | `{message}` |
| GET | `/genres` | PUBLIC | Danh sách thể loại phim | — | `{genres[]}` |
| POST | `/admin/genres` | ADMIN | Tạo thể loại mới | `{name}` | `{genre}` |

---

## 6. Rooms & Seat Types (`/cinemas/{cinemaId}/rooms`)

| Method | Path | Auth | Mô tả | Request Body | Response |
|---|---|---|---|---|---|
| GET | `/cinemas/{cinemaId}/rooms` | CINEMA/BRAND | Danh sách phòng chiếu | — | `{rooms[]}` |
| POST | `/cinemas/{cinemaId}/rooms` | CINEMA | Tạo phòng mới | `{name, totalRows, totalCols}` | `{room}` |
| GET | `/cinemas/{cinemaId}/rooms/{roomId}` | CINEMA/BRAND | Chi tiết phòng + sơ đồ ghế | — | `{room, seats[]}` |
| PATCH | `/cinemas/{cinemaId}/rooms/{roomId}` | CINEMA | Cập nhật tên phòng | `{name}` | `{room}` |
| DELETE | `/cinemas/{cinemaId}/rooms/{roomId}` | CINEMA | Vô hiệu hóa phòng (nếu không có screening tương lai) | — | `{message}` |

### 6.1 Seat Management

| Method | Path | Auth | Mô tả | Request Body | Response |
|---|---|---|---|---|---|
| PUT | `/cinemas/{cinemaId}/rooms/{roomId}/seats` | CINEMA | Cấu hình toàn bộ sơ đồ ghế (bulk upsert) | `{seats[{rowLabel, colNumber, seatTypeId, isCoupleSeat}]}` | `{count}` |

### 6.2 Seat Types

| Method | Path | Auth | Mô tả | Request Body | Response |
|---|---|---|---|---|---|
| GET | `/cinemas/{cinemaId}/seat-types` | CINEMA/BRAND/PUBLIC | Danh sách loại ghế của cinema | — | `{seatTypes[]}` |
| POST | `/cinemas/{cinemaId}/seat-types` | CINEMA | Tạo loại ghế mới | `{name, colorHex, basePrice, description?}` | `{seatType}` |
| PATCH | `/cinemas/{cinemaId}/seat-types/{seatTypeId}` | CINEMA | Cập nhật loại ghế | partial body | `{seatType}` |

---

## 7. Screenings (`/screenings`)

| Method | Path | Auth | Mô tả | Request Body | Response |
|---|---|---|---|---|---|
| GET | `/screenings/{screeningId}` | PUBLIC | Chi tiết 1 suất chiếu | — | `{screening, room, movie, cinema}` |
| GET | `/screenings/{screeningId}/seats` | PUBLIC | Sơ đồ ghế real-time của suất chiếu | — | `{seats[{seatId, rowLabel, colNumber, seatType, price, status}]}` |
| GET | `/cinemas/{cinemaId}/screenings` | PUBLIC | Lịch chiếu của 1 cinema | `?movieId&date` | `{screenings[]}` |
| POST | `/cinemas/{cinemaId}/screenings` | CINEMA | Tạo suất chiếu mới | `{movieId, roomId, startTime}` | `{screening}` |
| PATCH | `/cinemas/{cinemaId}/screenings/{screeningId}` | CINEMA | Cập nhật / hủy suất chiếu | `{status?: CANCELLED}` | `{screening}` |

---

## 8. Bookings (`/bookings`)

| Method | Path | Auth | Mô tả | Request Body | Response |
|---|---|---|---|---|---|
| POST | `/bookings/hold` | PUBLIC | Giữ chỗ (tạo seat hold). Validate quy tắc chặn ghế đơn lẻ — trả 422 `ERR_SEAT_RULE_VIOLATION` nếu vi phạm. | `{screeningId, seatIds[]}` | `{bookingId, expiresAt, totalAmount}` |
| POST | `/bookings/{bookingId}/guest-info` | PUBLIC | Điền thông tin khách vãng lai | `{guestName, guestEmail, guestPhone}` | `{booking}` |
| POST | `/bookings/{bookingId}/apply-voucher` | MEMBER | Áp dụng voucher | `{voucherId}` | `{finalAmount, discountAmount}` |
| DELETE | `/bookings/{bookingId}/voucher` | MEMBER | Hủy áp dụng voucher | — | `{finalAmount}` |
| GET | `/bookings/{bookingId}` | PUBLIC | Xem thông tin booking (by bookingId + email/token) | — | `{booking, items[]}` |
| GET | `/users/me/bookings` | MEMBER | Lịch sử đặt vé của member | `?page&size&status` | `{bookings[], total}` |
| GET | `/bookings/guest-history` | PUBLIC (guestToken) | Lịch sử đặt vé của guest — truyền `guestToken` trong header | `Authorization: Bearer <guestToken>` | `{bookings[]}` |
| POST | `/bookings/{bookingId}/resend-ticket` | PUBLIC | Gửi lại email vé | `{email}` | `{message}` |
| GET | `/bookings/check-in/lookup` | STAFF | Tra cứu vé trước khi check-in (by QR hoặc bookingId) | `?qr=...` hoặc `?bookingId=...` | `{booking, guestName, seatLabels[], status}` |
| POST | `/bookings/{bookingId}/check-in` | STAFF | Check-in vé tại rạp — `staffId` lấy từ JWT. Trả 409 nếu đã check-in. | `—` | `{checkInSuccess: true, printStatus: "OK"\|"ERROR", printMessage?}` |
| POST | `/bookings/{bookingId}/reprint` | STAFF | Gửi lại lệnh in vé — không thay đổi trạng thái booking | `—` | `{printStatus, printMessage?}` |

---

## 9. Payments (`/payments`)

| Method | Path | Auth | Mô tả | Request Body | Response |
|---|---|---|---|---|---|
| POST | `/payments/initiate` | PUBLIC | Khởi tạo giao dịch thanh toán | `{bookingId, gateway: "VNPAY"\|"MOMO"\|"ZALOPAY", returnUrl}` | `{paymentUrl, transactionId}` |
| GET | `/payments/{transactionId}/status` | PUBLIC | Kiểm tra trạng thái giao dịch | — | `{status, bookingStatus}` |
| POST | `/payments/webhook/vnpay` | PUBLIC (IP whitelist) | VNPay IPN webhook | VNPay format | `{code: "00"}` |
| POST | `/payments/webhook/momo` | PUBLIC (IP whitelist) | MoMo IPN webhook | MoMo format | `{code: 0}` |
| POST | `/payments/webhook/zalopay` | PUBLIC (IP whitelist) | ZaloPay IPN callback | ZaloPay format | `{return_code: 1}` |

---

## 10. Loyalty (`/loyalty`)

| Method | Path | Auth | Mô tả | Request Body | Response |
|---|---|---|---|---|---|
| GET | `/loyalty/balance` | MEMBER | Số điểm và thống kê | — | `{points, lifetimePoints}` |
| GET | `/loyalty/transactions` | MEMBER | Lịch sử giao dịch điểm | `?page&size` | `{transactions[], total}` |
| POST | `/loyalty/redeem` | MEMBER | Đổi điểm lấy voucher | `{pointsToRedeem}` | `{voucher}` |
| GET | `/loyalty/vouchers` | MEMBER | Danh sách voucher còn hiệu lực | `?status` | `{vouchers[]}` |

---

## 11. Events (`/events`)

| Method | Path | Auth | Mô tả | Request Body | Response |
|---|---|---|---|---|---|
| GET | `/cinemas/{cinemaId}/events` | PUBLIC | Sự kiện đang active của rạp | — | `{events[]}` |
| POST | `/cinemas/{cinemaId}/events` | CINEMA | Tạo sự kiện / khuyến mãi đề xuất. Nếu `auto_approve_promotion = false` → status = PENDING, chờ Brand Admin duyệt. | `{name, description, proposalReason?, discountType, discountValue, validFrom, validUntil, appliesToSeatTypeId?}` | `{event, status}` |
| PATCH | `/cinemas/{cinemaId}/events/{eventId}` | CINEMA | Cập nhật sự kiện (chỉ khi PENDING/DRAFT) | partial body | `{event}` |
| DELETE | `/cinemas/{cinemaId}/events/{eventId}` | CINEMA | Vô hiệu hóa sự kiện | — | `{message}` |
| POST | `/brands/{brandId}/events` | BRAND | Tạo sự kiện cấp Brand (áp dụng toàn chuỗi) — auto APPROVED | `{name, discountType, discountValue, validFrom, validUntil, appliesToSeatTypeId?}` | `{event, status: APPROVED}` |
| PATCH | `/brands/{brandId}/events/{eventId}/approve` | BRAND | Duyệt đề xuất khuyến mãi từ Cinema Manager | `—` | `{event, status: APPROVED}` |
| PATCH | `/brands/{brandId}/events/{eventId}/reject` | BRAND | Từ chối đề xuất khuyến mãi | `{reason}` | `{event, status: REJECTED}` |
| GET | `/brands/{brandId}/events` | BRAND | Danh sách sự kiện của brand theo trạng thái | `?status&cinemaId&page` | `{events[], total}` |

---

## 12. Brand Config (`/brands/{brandId}/config`)

> Brand Admin cấu hình 13 tham số vận hành của toàn chuỗi (UC-028). Thay đổi có hiệu lực từ ngày hôm sau (`effective_from = CURRENT_DATE + 1`). Giá trị được cache Redis và invalidate khi có PUT.

| Method | Path | Auth | Mô tả | Request Body | Response |
|---|---|---|---|---|---|
| GET | `/brands/{brandId}/config` | BRAND | Lấy cấu hình hiện tại (merge defaults nếu chưa có bản ghi) | — | `{config: {seatHoldTtlSeconds, maxSeatsPerOrder, blockSingleSeatAtEdge, blockSingleSeatInMiddle, ignoreBlockWhenOccupancyLessThan, ignoreRuleBeforeShowtimeMinutes, seatTypeRowExempt[], cleaningBufferTimeMinutes, allowCinemaPromotion, autoApprovePromotion, allowManagerCreateStaff, effectiveFrom, updatedAt}}` |
| PUT | `/brands/{brandId}/config` | BRAND | Cập nhật một phần hoặc toàn bộ cấu hình | partial config body | `{config, effectiveFrom}` |

---

## 13. Notifications (`/notifications`)

| Method | Path | Auth | Mô tả | Request Body | Response |
|---|---|---|---|---|---|
| PATCH | `/users/me/notification-preferences` | MEMBER | Cập nhật tùy chọn thông báo | `{emailBookingConfirm: bool, pushCinemaEvents: bool}` | `{preferences}` |

---

## 14. Admin Dashboard (`/admin`)

| Method | Path | Auth | Mô tả | Request Body | Response |
|---|---|---|---|---|---|
| GET | `/admin/dashboard` | ADMIN | KPIs tổng hợp nền tảng | `?from&to` | `{totalBookings, totalRevenue, activeCinemas, pendingKYB}` |
| GET | `/admin/audit-logs` | ADMIN | Xem audit log | `?entityType&entityId&from&to&page` | `{logs[], total}` |
| GET | `/admin/audit-alerts` | ADMIN | Xem webhook race condition alerts chưa resolve | `?resolved=false&page` | `{alerts[], total}` |
| PATCH | `/admin/audit-alerts/{alertId}/resolve` | ADMIN | Đánh dấu alert đã xử lý | `{note?}` | `{alert}` |

---

## Error Codes Chuẩn

| Code | HTTP Status | Mô tả |
|---|---|---|
| `ERR_UNAUTHORIZED` | 401 | Token không hợp lệ hoặc hết hạn |
| `ERR_FORBIDDEN` | 403 | Không đủ quyền truy cập |
| `ERR_NOT_FOUND` | 404 | Resource không tồn tại |
| `ERR_VALIDATION` | 422 | Dữ liệu đầu vào không hợp lệ |
| `ERR_SEAT_ALREADY_HELD` | 409 | Ghế đã bị giữ bởi người khác |
| `ERR_BOOKING_EXPIRED` | 410 | Seat hold đã hết hạn |
| `ERR_DUPLICATE_PAYMENT` | 409 | Giao dịch này đã được xử lý |
| `ERR_VOUCHER_INVALID` | 422 | Voucher không hợp lệ hoặc đã sử dụng |
| `ERR_INSUFFICIENT_POINTS` | 422 | Không đủ điểm để đổi voucher |
| `ERR_ROOM_CONFLICT` | 409 | Phòng chiếu bị trùng lịch |
| `ERR_CINEMA_NOT_ACTIVE` | 403 | Cinema chưa được kích hoạt (KYB chưa duyệt) |
| `ERR_MOVIE_NOT_ASSIGNED` | 403 | Phim chưa được phân bổ cho cinema này |
| `ERR_SEAT_RULE_VIOLATION` | 422 | Vi phạm quy tắc chừa ghế đơn lẻ — body có `violatingSeatIds[]` và `ruleViolated` |
| `ERR_ALREADY_CHECKED_IN` | 409 | Vé đã được check-in — body có `checkedInAt`, `checkedInBy` |
| `ERR_WRONG_CINEMA` | 403 | Ticket Staff đang check-in vé thuộc rạp khác ngoài scope |
| `ERR_SHOWTIME_ENDED` | 422 | Suất chiếu đã kết thúc, không thể check-in |
| `ERR_GUEST_ACCESS_EXPIRED` | 401 | Guest Access Token hết hạn — client cần khởi tạo OTP flow |
| `ERR_CINEMA_NOT_VERIFIED` | 403 | Cinema đang ở INFRA_READY — chưa đủ điều kiện mở bán vé |
