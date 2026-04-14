# API Specification — OMoTickBS

> Base URL: `/api/v1`  
> **Cách implement:** `server.servlet.context-path=/api/v1` trong `application.properties`. Controllers chỉ khai báo path ngắn (ví dụ: `@RequestMapping("auth")`), không lặp lại prefix.  
> Tất cả endpoints trả về JSON với format chuẩn:
> ```json
> { "success": true, "data": {...}, "message": "OK" }
> { "success": false, "error": { "code": "ERR_CODE", "message": "..." } }
> ```
> Authentication: `Authorization: Bearer <JWT>` (trừ các endpoint public)  
> RBAC: `[PUBLIC]` = không cần auth, `[MEMBER]` = user đăng nhập, `[CINEMA]` = CINEMA_MANAGER, `[BRAND]` = BRAND_ADMIN, `[ADMIN]` = SUPER_ADMIN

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

### 3.1 Self-Service Onboarding (UC-020)

| Method | Path | Auth | Mô tả | Request Body | Response |
|---|---|---|---|---|---|
| GET | `/brands/check-name` | MEMBER | Kiểm tra tên brand trùng. Gọi `onBlur` input tên. | `?name={name}` | `{exists: bool}` |
| POST | `/brands/draft` | MEMBER | Lưu thông tin cơ bản (Step 2). Token JWT xác định `owner_id`. | `{name, logoUrl, description}` | `{brandId, status: DRAFT}` |
| POST | `/brands/{brandId}/documents` | MEMBER | Tải lên giấy tờ pháp lý (Step 3). `@RequestPart` xử lý song song file và JSON. | `multipart/form-data: [{file, document_type, note}]` | `{documentIds[]}` |
| POST | `/brands/{brandId}/cinemas` | MEMBER | Lưu rạp chính (Step 4). Tự động gán `is_primary = true`. | `{name, address, province, lat, long, ...}` | `{cinemaId}` |
| POST | `/brands/{brandId}/submit` | MEMBER | Transaction: `DRAFT` → `PENDING`, commit toàn bộ (Step 5). | — | `{brandId, status: PENDING}` |

### 3.2 Brand Management

| Method | Path | Auth | Mô tả | Request Body | Response |
|---|---|---|---|---|---|
| GET | `/brands/{brandId}` | BRAND | Thông tin brand của mình | — | `{brand}` |
| PATCH | `/brands/{brandId}` | BRAND | Cập nhật thông tin brand | `{name?, logoUrl?, description?}` | `{brand}` |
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
| GET | `/admin/brands/{brandId}` | ADMIN | Chi tiết hồ sơ brand + tài liệu KYB | — | `{brand, documents[], cinema}` |
| PATCH | `/admin/brands/{brandId}/approve` | ADMIN | Duyệt brand → `ACTIVE`; gán scope `BRAND_ADMIN` cho `owner_id`. | — | `{brand, message}` |
| PATCH | `/admin/brands/{brandId}/reject` | ADMIN | Từ chối brand, giữ `PENDING`. | `{reason}` | `{message}` |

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
| PATCH | `/admin/kyb/{documentId}/approve` | ADMIN | Duyệt hồ sơ | — | `{message, cinemaStatus: ACTIVE}` |
| PATCH | `/admin/kyb/{documentId}/reject` | ADMIN | Từ chối hồ sơ | `{reason}` | `{message}` |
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
| POST | `/bookings/hold` | PUBLIC | Giữ chỗ (tạo seat hold) | `{screeningId, seatIds[]}` | `{bookingId, expiresAt, totalAmount}` |
| POST | `/bookings/{bookingId}/guest-info` | PUBLIC | Điền thông tin khách vãng lai | `{guestName, guestEmail, guestPhone}` | `{booking}` |
| POST | `/bookings/{bookingId}/apply-voucher` | MEMBER | Áp dụng voucher | `{voucherId}` | `{finalAmount, discountAmount}` |
| DELETE | `/bookings/{bookingId}/voucher` | MEMBER | Hủy áp dụng voucher | — | `{finalAmount}` |
| GET | `/bookings/{bookingId}` | PUBLIC | Xem thông tin booking (by bookingId + email/token) | — | `{booking, items[]}` |
| GET | `/users/me/bookings` | MEMBER | Lịch sử đặt vé của member | `?page&size&status` | `{bookings[], total}` |
| POST | `/bookings/{bookingId}/resend-ticket` | PUBLIC | Gửi lại email vé | `{email}` | `{message}` |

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
| POST | `/cinemas/{cinemaId}/events` | CINEMA | Tạo sự kiện mới | `{name, description, discountType, discountValue, validFrom, validUntil, appliesToSeatTypeId?}` | `{event}` |
| PATCH | `/cinemas/{cinemaId}/events/{eventId}` | CINEMA | Cập nhật sự kiện | partial body | `{event}` |
| DELETE | `/cinemas/{cinemaId}/events/{eventId}` | CINEMA | Vô hiệu hóa sự kiện | — | `{message}` |

---

## 12. Notifications (`/notifications`)

| Method | Path | Auth | Mô tả | Request Body | Response |
|---|---|---|---|---|---|
| PATCH | `/users/me/notification-preferences` | MEMBER | Cập nhật tùy chọn thông báo | `{emailBookingConfirm: bool, pushCinemaEvents: bool}` | `{preferences}` |

---

## 13. Admin Dashboard (`/admin`)

| Method | Path | Auth | Mô tả | Request Body | Response |
|---|---|---|---|---|---|
| GET | `/admin/dashboard` | ADMIN | KPIs tổng hợp nền tảng | `?from&to` | `{totalBookings, totalRevenue, activeCinemas, pendingKYB}` |
| GET | `/admin/audit-logs` | ADMIN | Xem audit log | `?entityType&entityId&from&to&page` | `{logs[], total}` |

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
