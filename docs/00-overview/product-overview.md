# Product Overview — OMoTickBS

> **Tagline:** Nền tảng bán vé xem phim trực tuyến kết nối toàn bộ chuỗi rạp Việt Nam.

---

## 1. Tầm nhìn hệ thống (System Vision)

OMoTickBS là một **nền tảng SaaS B2B2C** cho phép:

- **B2B:** Các chuỗi rạp (Brand) và rạp đơn lẻ (Cinema) đăng ký, quản lý vận hành và bán vé thông qua hệ thống tập trung.
- **B2C:** Khách hàng — cả khách vãng lai lẫn thành viên đăng ký — tra cứu lịch chiếu, chọn ghế, thanh toán và nhận vé QR code qua email trong một luồng liền mạch.

Mục tiêu của OMoTickBS là thay thế quy trình bán vé phân tán, thiếu liên kết hiện tại của ngành rạp chiếu phim Việt Nam bằng một hệ sinh thái số thống nhất — từ quản lý phim, lịch chiếu, đặt chỗ, đến thanh toán và chương trình khách hàng thân thiết.

---

## 2. Vấn đề cần giải quyết (Problem Statement)

| Góc nhìn | Vấn đề hiện tại |
|---|---|
| **Chuỗi rạp** | Mỗi brand tự vận hành hệ thống bán vé riêng lẻ, chi phí cao, không chuẩn hóa |
| **Cinema đơn lẻ** | Thiếu công cụ quản lý lịch chiếu, ghế ngồi và doanh thu real-time |
| **Khán giả** | Trải nghiệm mua vé không nhất quán giữa các rạp, thiếu thông tin phim tập trung |
| **Nhà phát hành phim** | Không có kênh phân phối lịch chiếu chuẩn hóa đến toàn bộ hệ thống rạp |

---

## 3. Các nhân vật chính (Core Actors)

| Nhân vật | Vai trò | Phạm vi |
|---|---|---|
| **Guest (Khách vãng lai)** | Mua vé không cần đăng nhập | Toàn hệ thống |
| **Member (Thành viên)** | Mua vé, tích điểm, dùng voucher, xem lịch sử | Toàn hệ thống |
| **Cinema Manager** | Quản lý vận hành 1 cụm rạp: phòng chiếu, ghế, lịch chiếu, sự kiện | Phạm vi 1 Cinema |
| **Brand Admin** | Quản lý toàn bộ rạp thuộc 1 chuỗi: pull phim, mở rạp mới, report | Phạm vi 1 Brand |
| **Super Admin** | Quản lý toàn nền tảng: duyệt KYB, push phim, config hệ thống | Toàn nền tảng |
| **Ticket Staff** | Nhân viên tại quầy: check-in QR và in vé vật lý cho khách | Phạm vi 1 Cinema |

---

## 4. Bốn trụ cột sản phẩm (Core Product Pillars)

### Pillar 1 — Ticket Booking (Đặt vé)
Luồng đặt vé đơn giản, nhanh chóng cho cả khách vãng lai và thành viên đăng nhập. Hỗ trợ chọn ghế real-time, giữ chỗ tạm thời trong 15 phút, thanh toán qua VNPay / MoMo / ZaloPay, và nhận vé QR Code qua email.

### Pillar 2 — Cinema Management (Quản lý Rạp)
Công cụ toàn diện cho Cinema Manager và Brand Admin để cấu hình phòng chiếu, loại ghế, giá vé, lịch chiếu, sự kiện và khuyến mãi theo từng rạp.

### Pillar 3 — Movie Distribution Pipeline (Phân phối Phim)
Quy trình chuẩn hóa: Super Admin đẩy (push) thông tin phim lên nền tảng → Brand Admin kéo (pull) có chọn lọc về danh mục của chuỗi → Cinema Manager phân bổ lịch chiếu cụ thể cho từng phòng.

### Pillar 4 — Loyalty & Membership (Thành viên & Tích điểm)
Chương trình tích điểm tự động theo giá trị giao dịch (1 điểm / 10.000 VNĐ), đổi điểm lấy voucher giảm giá, lưu lịch sử mua vé, và hỗ trợ discount yêu cầu đăng nhập (giảm giá thành viên, ngày lễ, sự kiện đặc biệt).

---

## 5. Tổng quan tính năng (High-Level Feature List)

### 5.1 Dành cho khách hàng (Customer-Facing)

- [ ] Tra cứu phim đang chiếu / sắp chiếu theo rạp, tỉnh thành, thể loại
- [ ] Xem chi tiết phim (thông tin, trailer, thể loại, thời lượng, ngôn ngữ)
- [ ] Chọn lịch chiếu, phòng chiếu
- [ ] Sơ đồ ghế real-time (ghế đã đặt, đang giữ, còn trống)
- [ ] Đặt vé không cần đăng nhập (Guest Booking) — yêu cầu email + số điện thoại
- [ ] Tra cứu lịch sử vé (Guest) qua email + OTP một lần — không cần tài khoản
- [ ] Gửi lại vé và QR Code về email (Guest hoặc Member)
- [ ] Đặt vé khi đăng nhập — áp dụng voucher, điểm thành viên
- [ ] Thanh toán qua VNPay / MoMo / ZaloPay
- [ ] Nhận vé QR Code qua email (Resend)
- [ ] Đăng ký / đăng nhập tài khoản thành viên
- [ ] Xem lịch sử đặt vé
- [ ] Quản lý điểm thành viên và voucher
- [ ] Xem sự kiện đặc biệt và khuyến mãi của rạp

### 5.2 Dành cho Cinema Manager

- [ ] Dashboard tổng quan doanh thu rạp (KPI: doanh thu, vé, lấp đầy, phim ăn khách; breakdown theo phim/phòng/ghế/payment)
- [ ] Quản lý phòng chiếu (Room): tạo, cấu hình sơ đồ ghế
- [ ] Quản lý loại ghế và bảng giá (seat types + pricing rules)
- [ ] Lập lịch chiếu phim (Screening): chọn phim từ danh mục brand, chọn phòng, giờ chiếu
- [ ] Đề xuất sự kiện và khuyến mãi (nếu Brand Admin bật quyền) — trạng thái PENDING chờ duyệt
- [ ] Xem danh sách đặt vé theo suất chiếu
- [ ] Quản lý tài khoản Ticket Staff (nếu Brand Admin gán quyền)

### 5.3 Dành cho Brand Admin

- [ ] Dashboard tổng quan toàn chuỗi rạp (4 tầng: Financial Health, Movie Portfolio, Cinema Ranking, Compliance)
- [ ] Quản lý danh sách cinema thuộc chuỗi; thay đổi rạp chính (Primary Cinema)
- [ ] Khai báo hạ tầng rạp (Onboarding Infrastructure): loại phòng, loại ghế, bảng giá cơ sở
- [ ] Kéo (pull) phim từ catalog của nền tảng về danh mục chuỗi
- [ ] Phân bổ phim và chỉ tiêu lịch chiếu cho các cinema trong chuỗi
- [ ] Tạo và kiểm soát khuyến mãi toàn chuỗi; duyệt / từ chối đề xuất từ Cinema Manager
- [ ] Gửi hồ sơ mở rạp mới (KYB) và theo dõi trạng thái (PENDING / CONDITIONALLY_APPROVED / VERIFIED / REJECTED)
- [ ] Quản lý tài khoản Cinema Manager (tạo, gán scope, khóa, reset mật khẩu)
- [ ] Quản lý tài khoản Ticket Staff
- [ ] Cấu hình chính sách vận hành Brand (UC-028): seat hold TTL, số ghế tối đa, quy tắc chặn ghế, cleaning buffer, auto-approve promotion, ...

### 5.4 Dành cho Super Admin

- [ ] Dashboard tổng quan toàn nền tảng
- [ ] Duyệt hồ sơ KYB của Brand và Cinema — hỗ trợ 3 kết quả: Duyệt toàn phần (ACTIVE), Duyệt từng phần / Infra-only (INFRA_READY), Từ chối (REJECTED + lý do)
- [ ] Đẩy (push) thông tin phim mới lên nền tảng
- [ ] Quản lý danh mục thể loại phim
- [ ] Quản lý người dùng và phân quyền (tìm kiếm, khóa, reset mật khẩu)
- [ ] Xem audit log toàn hệ thống (filter theo entity type / actor / thời gian; xuất CSV)

### 5.5 Dành cho Ticket Staff (Nhân viên bán vé)

- [ ] Đăng nhập vào Staff Web / App với tài khoản được Brand Admin / Cinema Manager cấp
- [ ] Quét mã QR hoặc nhập Booking ID để tra cứu thông tin vé
- [ ] Xác nhận check-in (Booking → `CHECKED_IN`); ghi nhận staff_id + timestamp
- [ ] Phát hiện gian lận: cảnh báo rõ khi vé đã `CHECKED_IN`; từ chối vé sai rạp
- [ ] In vé vật lý / hóa đơn qua máy in nhiệt; nút "In lại" không thay đổi trạng thái booking

---

## 6. Phạm vi phiên bản (Release Scope)

| Phiên bản | Nội dung chính | Trạng thái |
|---|---|---|
| **V1 (MVP)** | Onboarding KYB, Movie Pipeline, Booking (Guest + Member), VNPay, Loyalty cơ bản | In Development |
| **V2** | MoMo + ZaloPay, Cinema Events, Loyalty tier, Advanced Discounts | Planned |
| **V3** | Mobile App, Analytics Dashboard, AI Recommendations | Future |

---

## 7. Các ràng buộc chính (Key Constraints)

- **Thị trường:** Việt Nam — giao diện và nội dung tiếng Việt (V1)
- **Pháp lý:** Yêu cầu KYB (Know Your Business) trước khi rạp được phép bán vé trực tuyến; hỗ trợ duyệt từng phần (INFRA_READY) để cho phép cấu hình hạ tầng trong khi chờ duyệt đầy đủ
- **Thanh toán:** Chỉ hỗ trợ nội địa (VNPay, MoMo, ZaloPay) trong V1
- **Hủy vé:** V1 không hỗ trợ hủy vé sau khi thanh toán thành công
- **Offline:** Không tích hợp POS phần cứng tại quầy; check-in và in vé qua giao diện web (Staff Web) được hỗ trợ trong V1
