# Use Cases — OMoTickBS

> Mọi Use Case đều có format chuẩn: **Mã UC**, Actor chính, Tiền điều kiện, Luồng chính, Luồng thay thế / ngoại lệ, Hậu điều kiện.
> Cross-reference: Mỗi UC phải map đến ít nhất 1 API endpoint trong `api-spec.md`.

---

## Nhóm 1: Đặt Vé (Booking)

### UC-001: Tìm kiếm phim và lịch chiếu

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Guest (P-01), Member (P-02) |
| **Tiền điều kiện** | Không yêu cầu |
| **Luồng chính** | 1. User vào trang chủ → 2. Nhập từ khóa (tên phim, rạp, tỉnh thành) hoặc dùng filter (thể loại, ngày) → 3. Hệ thống trả danh sách phim + lịch chiếu phù hợp → 4. User chọn phim để xem chi tiết |
| **Luồng thay thế** | Không có kết quả → hiển thị "Không tìm thấy phim phù hợp" + gợi ý phim đang chiếu |
| **Hậu điều kiện** | User thấy danh sách phim / lịch chiếu phù hợp |

---

### UC-002: Xem chi tiết phim

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Guest (P-01), Member (P-02) |
| **Tiền điều kiện** | UC-001 đã hoàn thành |
| **Luồng chính** | 1. User chọn phim từ kết quả tìm kiếm → 2. Hệ thống hiển thị: poster, tên, thể loại, thời lượng, giới hạn tuổi, mô tả, trailer URL, danh sách suất chiếu theo rạp → 3. User chọn suất chiếu để tiến hành đặt vé |
| **Luồng thay thế** | Phim chưa có suất chiếu → hiển thị "Sắp chiếu" |
| **Hậu điều kiện** | User được điều hướng đến UC-003 |

---

### UC-003: Chọn ghế

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Guest (P-01), Member (P-02) |
| **Tiền điều kiện** | User đã chọn suất chiếu cụ thể |
| **Luồng chính** | 1. Hệ thống hiển thị sơ đồ ghế (seat map) theo phòng chiếu → 2. Ghế màu xanh: trống; Màu xám: đã đặt; Màu vàng: đang được giữ → 3. User click chọn ghế (tối đa 8 ghế / lần) → 4. Hệ thống hiển thị tổng tiền tạm tính → 5. User bấm "Đặt ghế" → 6. Hệ thống tạo seat hold (Redis, TTL 15 phút) và điều hướng đến UC-004 |
| **Luồng thay thế** | Ghế bị hold bởi user khác trong lúc chọn → báo lỗi, yêu cầu chọn lại |
| **Điều kiện đặc biệt** | Ghế COUPLE phải chọn theo cặp (chẵn) |
| **Hậu điều kiện** | Seat hold tồn tại trong Redis, có TTL 15 phút |

---

### UC-004: Đặt vé — Khách vãng lai (Guest Booking)

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Guest (P-01) |
| **Tiền điều kiện** | Seat hold đã được tạo (UC-003) |
| **Luồng chính** | 1. Hệ thống yêu cầu: Họ tên, Email, Số điện thoại → 2. Guest nhập thông tin → 3. (Tùy chọn) Chọn phương thức thanh toán: VNPay / MoMo / ZaloPay → 4. Guest bấm "Xác nhận đặt vé" → 5. Hệ thống tạo booking record → 6. Điều hướng đến UC-006 (thanh toán) |
| **Luồng thay thế** | Seat hold hết hạn trước khi confirm → báo lỗi, quay về UC-003 |
| **Hậu điều kiện** | Booking record ở trạng thái `PENDING_PAYMENT` |

---

### UC-005: Đặt vé — Thành viên (Member Booking)

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Member (P-02) |
| **Tiền điều kiện** | Member đã đăng nhập; Seat hold đã được tạo (UC-003) |
| **Luồng chính** | 1. Hệ thống tự điền thông tin từ profile → 2. Hệ thống hiển thị điểm thành viên hiện tại và voucher có thể áp dụng → 3. Member tùy chọn chọn voucher → 4. Hệ thống tính lại tổng tiền → 5. Member chọn phương thức thanh toán → 6. Bấm "Xác nhận đặt vé" → 7. Hệ thống tạo booking record (ghi nhận voucher nếu có) → 8. Điều hướng đến UC-006 |
| **Luồng thay thế** | Voucher hết hạn hoặc không đủ điều kiện → thông báo và cho phép đặt không dùng voucher |
| **Hậu điều kiện** | Booking record ở trạng thái `PENDING_PAYMENT`; Voucher bị khóa tạm thời |

---

### UC-006: Thanh toán

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Guest (P-01), Member (P-02) |
| **Tiền điều kiện** | Booking record ở trạng thái `PENDING_PAYMENT` |
| **Luồng chính** | 1. Hệ thống tạo payment request và chuyển hướng đến trang payment gateway (VNPay / MoMo / ZaloPay) → 2. User hoàn thành thanh toán trên trang gateway → 3. Gateway gửi webhook về hệ thống → 4. Hệ thống xác minh chữ ký webhook → 5. Cập nhật booking → `CONFIRMED`; cập nhật ghế → `BOOKED` → 6. Gửi vé QR Code qua email (Resend) → 7. Nếu Member: tích điểm loyalty |
| **Luồng thay thế — Thất bại** | Gateway trả về thất bại → booking → `PAYMENT_FAILED`; seat hold được giải phóng |
| **Luồng thay thế — Timeout** | Sau 15 phút không có webhook → job tự động release seat hold; booking → `EXPIRED` |
| **Hậu điều kiện** | Booking `CONFIRMED`; QR Code gửi đến email; Nếu Member: điểm được cộng |

---

### UC-007: Xem lịch sử đặt vé

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Member (P-02) |
| **Tiền điều kiện** | Member đã đăng nhập |
| **Luồng chính** | 1. Member vào trang "Lịch sử vé" → 2. Hệ thống hiển thị danh sách các booking đã thực hiện (thành công, thất bại, hết hạn) → 3. Member có thể click vào từng booking để xem chi tiết và tái hiển thị mã QR |
| **Hậu điều kiện** | Member xem được lịch sử |

---

### UC-008: Gửi lại vé qua email

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Guest (P-01), Member (P-02) |
| **Tiền điều kiện** | Booking ở trạng thái `CONFIRMED` |
| **Luồng chính** | 1. User nhập mã booking + email → 2. Hệ thống xác minh khớp → 3. Gửi lại email vé |
| **Hậu điều kiện** | Email vé được gửi lại |

---

## Nhóm 2: Vận hành Rạp (Cinema Operations)

### UC-011: Tạo và cấu hình phòng chiếu

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Cinema Manager (P-03) |
| **Tiền điều kiện** | Cinema ở trạng thái `ACTIVE` |
| **Luồng chính** | 1. Cinema Manager vào "Quản lý Phòng" → 2. Bấm "Thêm phòng" → 3. Nhập: tên phòng, sức chứa, số hàng, số cột → 4. Định nghĩa loại ghế (seat types) và map vào từng vị trí (hàng·cột) → 5. Lưu |
| **Hậu điều kiện** | Phòng chiếu mới được tạo với sơ đồ ghế hoàn chỉnh |

---

### UC-012: Định nghĩa loại ghế và giá

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Cinema Manager (P-03) |
| **Tiền điều kiện** | Cinema ở trạng thái `ACTIVE` |
| **Luồng chính** | 1. Vào "Loại Ghế & Giá" → 2. Tạo loại ghế mới (tên, màu hiển thị, giá cơ bản) → 3. Gắn loại ghế vào ghế cụ thể trong phòng → 4. Có thể định nghĩa pricing rule theo ngày/giờ |
| **Hậu điều kiện** | Seat types và pricing rules được lưu, áp dụng cho các suất chiếu mới |

---

### UC-013: Lập lịch chiếu phim

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Cinema Manager (P-03) |
| **Tiền điều kiện** | Phim đã được Brand Admin phân bổ cho cinema; Phòng chiếu đã cấu hình |
| **Luồng chính** | 1. Vào "Lịch Chiếu" → 2. Bấm "Thêm suất chiếu" → 3. Chọn phim từ danh sách đã được phân bổ → 4. Chọn phòng chiếu → 5. Chọn ngày và giờ bắt đầu → 6. Hệ thống tự tính giờ kết thúc (+ thời lượng phim) → 7. Hệ thống kiểm tra trùng phòng → 8. Lưu |
| **Luồng thay thế** | Trùng phòng chiếu → cảnh báo và không cho lưu |
| **Hậu điều kiện** | Suất chiếu được tạo, ghế khởi tạo trạng thái `AVAILABLE` |

---

### UC-014: Tạo sự kiện / khuyến mãi tại rạp

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Cinema Manager (P-03) |
| **Tiền điều kiện** | Cinema ở trạng thái `ACTIVE` |
| **Luồng chính** | 1. Vào "Sự Kiện" → 2. Tạo sự kiện mới: tên, thời gian bắt đầu/kết thúc, loại giảm giá (% hoặc số tiền cố định), điều kiện áp dụng (ngày lễ, loại ghế, giờ chiếu) → 3. Lưu; Event áp dụng tự động trong khoảng thời gian đã định |
| **Hậu điều kiện** | Event được lưu, tự động áp dụng giảm giá trong luồng đặt vé |

---

### UC-015: Xem báo cáo doanh thu suất chiếu

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Cinema Manager (P-03), Brand Admin (P-04) |
| **Tiền điều kiện** | Có ít nhất 1 booking đã confirmed |
| **Luồng chính** | 1. Truy cập Dashboard → 2. Chọn suất chiếu hoặc khoảng thời gian → 3. Hệ thống hiển thị: tổng vé bán, doanh thu, tỷ lệ lấp đầy, breakdown theo loại ghế |
| **Hậu điều kiện** | Manager xem được báo cáo |

---

## Nhóm 3: Quản lý Chuỗi Rạp (Brand Management)

### UC-020: Đăng ký Brand — Self-Service Onboarding

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Đối tác (P-06) muốn trở thành Brand Admin |
| **Tiền điều kiện** | Đối tác đã đăng ký và đăng nhập tài khoản cơ bản (UC-041) |
| **Luồng chính** | 1. Đăng nhập tài khoản cơ bản → 2. Nhập Tên brand, Logo, Mô tả; `onBlur` tên auto-gọi `GET /brands/check-name` → `POST /brands/draft` nhận `brandId` → 3. Upload 6 loại giấy tờ pháp lý, mỗi loại có trường `note` tùy chọn → `POST /brands/{brandId}/documents` → 4. Nhập thông tin rạp chính, hệ thống gán `is_primary=true` → `POST /brands/{brandId}/cinemas` → 5. Tích chọn điều khoản → `POST /brands/{brandId}/submit`; transaction chuyển `DRAFT→PENDING`. Mỗi bước hoàn thành đều lưu ngay vào DB với `status=DRAFT`; nếu thoát giữa chừng, lần sau đăng nhập tiếp tục từ bước chưa xong. |
| **Luồng thay thế — Tên trùng** | `check-name` trả về `true` → hiển thị lỗi inline, block Submit Step 2 cho đến khi đổi tên. |
| **Luồng thay thế — Super Admin tự tạo** | Có thể bỏ qua Step 3 (giấy tờ), tự gán sau; sau khi submit Brand tự động chuyển `ACTIVE` bỏ qua bước `PENDING`. |
| **Hậu điều kiện** | Brand `PENDING`; `owner_id` = tài khoản người gửi; chờ Super Admin duyệt (UC-035). |

---

### UC-021: Kéo phim về danh mục chuỗi (Pull Movie)

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Brand Admin (P-04) |
| **Tiền điều kiện** | Phim đã được Super Admin push lên nền tảng; Brand ở trạng thái `ACTIVE` |
| **Luồng chính** | 1. Vào "Danh Mục Phim" → 2. Chọn tab "Catalog Nền Tảng" → 3. Xem danh sách phim chưa pull → 4. Chọn phim và bấm "Pull về danh mục" → 5. Hệ thống liên kết phim với brand |
| **Hậu điều kiện** | Phim xuất hiện trong danh mục của brand; Brand Admin có thể phân bổ cho cinema |

---

### UC-022: Phân bổ phim cho cinema

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Brand Admin (P-04) |
| **Tiền điều kiện** | Phim đã được pull về danh mục brand (UC-021); Cinema ở trạng thái `ACTIVE` |
| **Luồng chính** | 1. Chọn phim trong danh mục brand → 2. Bấm "Phân bổ cho rạp" → 3. Chọn 1 hoặc nhiều cinema thuộc chuỗi → 4. Xác nhận → 5. Hệ thống tạo liên kết phim-cinema |
| **Hậu điều kiện** | Cinema Manager của rạp được chọn có thể thấy phim trong danh sách khi lập lịch chiếu |

---

### UC-023: Nộp hồ sơ KYB cho rạp chi nhánh mới

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Brand Admin (P-04) |
| **Tiền điều kiện** | Brand ở trạng thái `ACTIVE` |
| **Luồng chính** | 1. Vào "Quản lý Rạp" → 2. Bấm "Thêm rạp mới" → 3. Nhập thông tin rạp: tên, địa chỉ, tỉnh thành, tọa độ → 4. Tạo tài khoản Cinema Manager mới → 5. Upload hồ sơ pháp lý (Cloudinary) → 6. Gửi hồ sơ để duyệt → 7. Cinema ở trạng thái `PENDING` |
| **Hậu điều kiện** | Cinema mới được tạo với trạng thái `PENDING`; Hồ sơ KYB gửi đến queue duyệt của Super Admin |

---

### UC-024: Quản lý tài khoản Cinema Manager

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Brand Admin (P-04) |
| **Tiền điều kiện** | Brand đã có cinema |
| **Luồng chính** | 1. Vào "Quản lý Nhân sự" → 2. Tạo tài khoản mới hoặc gán role `CINEMA_MANAGER` cho user hiện có → 3. Chỉ định phạm vi: gắn với cinema cụ thể |
| **Hậu điều kiện** | User mới có thể đăng nhập Dashboard với phạm vi cinema được gán |

---

## Nhóm 4: Quản trị Nền tảng (Super Admin)

### UC-031: Đẩy phim lên nền tảng (Push Movie)

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Super Admin (P-05) |
| **Tiền điều kiện** | Tài khoản có role `SUPER_ADMIN` |
| **Luồng chính** | 1. Vào "Quản lý Phim" → 2. Bấm "Thêm phim mới" → 3. Nhập metadata: tên, thể loại, thời lượng, ngôn ngữ, giới hạn tuổi, mô tả, poster URL, trailer URL → 4. Lưu → 5. Phim có trạng thái `PUBLISHED` và hiển thị trong catalog cho Brand Admin |
| **Hậu điều kiện** | Phim mới có trong catalog nền tảng, Brand Admin có thể pull |

---

### UC-032: Duyệt hồ sơ KYB

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Super Admin (P-05) |
| **Tiền điều kiện** | Có hồ sơ KYB ở trạng thái `PENDING` |
| **Luồng chính** | 1. Vào "Duyệt KYB" → 2. Chọn hồ sơ → 3. Xem thông tin rạp + preview tài liệu đính kèm (Cloudinary viewer) → 4A. Bấm "Duyệt" → hồ sơ → `VERIFIED`; Cinema → `ACTIVE`; Ghi audit log; Gửi email thông báo Brand Admin → 4B. Bấm "Từ chối" → nhập lý do → hồ sơ → `REJECTED`; Cinema giữ nguyên `PENDING`; Gửi email thông báo |
| **Luồng thay thế** | Brand Admin sửa và nộp lại → hồ sơ quay về `PENDING`, tạo version mới |
| **Hậu điều kiện** | Cinema `ACTIVE` (nếu approved) hoặc Brand nhận được feedback (nếu rejected) |

---

### UC-033: Quản lý người dùng nền tảng

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Super Admin (P-05) |
| **Tiền điều kiện** | Người dùng tồn tại trong hệ thống |
| **Luồng chính** | 1. Vào "Quản lý Người Dùng" → 2. Tìm kiếm user theo email / số điện thoại → 3. Xem thông tin + lịch sử hoạt động → 4. Thực hiện: khóa tài khoản / mở khóa / reset mật khẩu |
| **Hậu điều kiện** | Trạng thái user được cập nhật |

---

### UC-034: Xem Audit Log

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Super Admin (P-05) |
| **Tiền điều kiện** | Không yêu cầu |
| **Luồng chính** | 1. Vào "Audit Log" → 2. Filter theo: entity type (Cinema, Brand, User, Booking), actor, khoảng thời gian → 3. Xem danh sách các thay đổi trạng thái |
| **Hậu điều kiện** | Super Admin xem được lịch sử thay đổi |

---

### UC-035: Duyệt đăng ký Brand

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Super Admin (P-05) |
| **Tiền điều kiện** | Có Brand ở trạng thái `PENDING` (từ UC-020) |
| **Luồng chính** | 1. Vào "Duyệt Brand" → 2. Chọn hồ sơ → 3. Hệ thống chỉ hiển thị các bước đối tác đã hoàn thành → 4A. Duyệt: Brand → `ACTIVE`; thêm `user_role_scopes` cho `owner_id` với role `BRAND_ADMIN` + `brand_id`; gửi email thông báo; ghi audit log → 4B. Từ chối: nhập lý do; Brand giữ `PENDING`; gửi email phản hồi đến tài khoản `owner_id`. |
| **Luồng thay thế** | Đối tác bổ sung tài liệu và submit lại → Brand quay về `PENDING`, tạo phiên bản mới cho documents. |
| **Hậu điều kiện** | Duyệt: Brand `ACTIVE`; `owner_id` được gán thêm scope `BRAND_ADMIN`. Từ chối: Brand `PENDING`; đối tác nhận email lý do. |

---

## Nhóm 5: Tài khoản & Loyalty (Member)

### UC-041: Đăng ký tài khoản thành viên

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Guest muốn trở thành Member |
| **Tiền điều kiện** | Email chưa tồn tại trong hệ thống |
| **Luồng chính** | 1. User vào trang đăng ký → 2. Nhập: Họ tên, Email, Mật khẩu, Số điện thoại → 3. Xác nhận email (verification link) → 4. Tài khoản được kích hoạt |
| **Hậu điều kiện** | Tài khoản Member được tạo; Loyalty account khởi tạo với 0 điểm |

---

### UC-042: Đăng nhập

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Member (P-02), Cinema Manager (P-03), Brand Admin (P-04), Super Admin (P-05) |
| **Tiền điều kiện** | Tài khoản tồn tại và `is_active = true` |
| **Luồng chính** | 1. Nhập email + mật khẩu → 2. Hệ thống xác thực → 3. Trả về JWT access token + refresh token → 4. Điều hướng đến Dashboard phù hợp với role |
| **Luồng thay thế** | Sai mật khẩu 5 lần → khóa tài khoản tạm thời 30 phút |
| **Hậu điều kiện** | JWT được issue; User ở trạng thái đăng nhập |

---

### UC-043: Đổi điểm lấy voucher

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Member (P-02) |
| **Tiền điều kiện** | Member có ≥ 100 điểm trong loyalty account |
| **Luồng chính** | 1. Vào "Điểm & Voucher" → 2. Xem số điểm hiện tại → 3. Chọn "Đổi voucher" → 4. Chọn mệnh giá voucher (100pt = 10.000 VNĐ; 200pt = 20.000 VNĐ...) → 5. Xác nhận → 6. Điểm bị trừ; Voucher được tạo với thời hạn 30 ngày |
| **Luồng thay thế** | Không đủ điểm → thông báo và hiển thị số điểm cần thêm |
| **Hậu điều kiện** | Voucher mới trong wallet của Member |

---

### UC-044: Áp dụng voucher khi đặt vé

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Member (P-02) |
| **Tiền điều kiện** | Member đăng nhập; Có voucher còn hiệu lực trong wallet; Đang ở bước checkout (UC-005) |
| **Luồng chính** | 1. Tại bước checkout → 2. Hệ thống tự gợi ý voucher phù hợp → 3. Member chọn voucher → 4. Hệ thống tính lại tổng tiền (không âm; min = 0) → 5. Member xác nhận đặt vé |
| **Luồng thay thế** | Voucher hết hạn giữa chừng → thông báo; cho phép đặt không dùng voucher |
| **Hậu điều kiện** | Voucher được đánh dấu `USED` sau khi booking `CONFIRMED` |

---

## Bảng tóm tắt Use Cases

| UC | Tên | Actor | Priority |
|---|---|---|---|
| UC-001 | Tìm kiếm phim | Guest, Member | P0 |
| UC-002 | Xem chi tiết phim | Guest, Member | P0 |
| UC-003 | Chọn ghế | Guest, Member | P0 |
| UC-004 | Guest Booking | Guest | P0 |
| UC-005 | Member Booking | Member | P0 |
| UC-006 | Thanh toán | Guest, Member | P0 |
| UC-007 | Xem lịch sử vé | Member | P1 |
| UC-008 | Gửi lại vé | Guest, Member | P1 |
| UC-011 | Tạo phòng chiếu | Cinema Manager | P0 |
| UC-012 | Định nghĩa loại ghế & giá | Cinema Manager | P0 |
| UC-013 | Lập lịch chiếu | Cinema Manager | P0 |
| UC-014 | Tạo sự kiện khuyến mãi | Cinema Manager | P1 |
| UC-015 | Báo cáo doanh thu | Cinema Manager, Brand Admin | P1 |
| UC-020 | Đăng ký Brand (Self-Service Onboarding) | Đối tác (Partner) | P0 |
| UC-021 | Pull phim về catalog | Brand Admin | P0 |
| UC-022 | Phân bổ phim cho cinema | Brand Admin | P0 |
| UC-023 | Nộp hồ sơ KYB rạp mới | Brand Admin | P0 |
| UC-024 | Quản lý Cinema Manager | Brand Admin | P1 |
| UC-031 | Push phim lên nền tảng | Super Admin | P0 |
| UC-032 | Duyệt hồ sơ KYB (Cinema) | Super Admin | P0 |
| UC-033 | Quản lý người dùng | Super Admin | P1 |
| UC-034 | Xem Audit Log | Super Admin | P1 |
| UC-035 | Duyệt đăng ký Brand | Super Admin | P0 |
| UC-041 | Đăng ký tài khoản | Guest | P0 |
| UC-042 | Đăng nhập | All staff + Member | P0 |
| UC-043 | Đổi điểm lấy voucher | Member | P1 |
| UC-044 | Áp dụng voucher | Member | P1 |
