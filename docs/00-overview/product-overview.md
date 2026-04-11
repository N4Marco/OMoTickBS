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
- [ ] Đặt vé khi đăng nhập — áp dụng voucher, điểm thành viên
- [ ] Thanh toán qua VNPay / MoMo / ZaloPay
- [ ] Nhận vé QR Code qua email (Resend)
- [ ] Đăng ký / đăng nhập tài khoản thành viên
- [ ] Xem lịch sử đặt vé
- [ ] Quản lý điểm thành viên và voucher
- [ ] Xem sự kiện đặc biệt và khuyến mãi của rạp

### 5.2 Dành cho Cinema Manager

- [ ] Dashboard tổng quan doanh thu rạp
- [ ] Quản lý phòng chiếu (Room): tạo, cấu hình sơ đồ ghế
- [ ] Quản lý loại ghế và bảng giá (seat types + pricing rules)
- [ ] Lập lịch chiếu phim (Screening): chọn phim từ danh mục brand, chọn phòng, giờ chiếu
- [ ] Tạo và quản lý sự kiện (Events) và khuyến mãi ngày lễ
- [ ] Xem danh sách đặt vé theo suất chiếu

### 5.3 Dành cho Brand Admin

- [ ] Dashboard tổng quan toàn chuỗi rạp
- [ ] Quản lý danh sách cinema thuộc chuỗi
- [ ] Kéo (pull) phim từ catalog của nền tảng về danh mục chuỗi
- [ ] Phân bổ phim cho các cinema trong chuỗi
- [ ] Gửi hồ sơ mở rạp mới (KYB) và theo dõi trạng thái
- [ ] Quản lý tài khoản Cinema Manager

### 5.4 Dành cho Super Admin

- [ ] Dashboard tổng quan toàn nền tảng
- [ ] Duyệt hồ sơ KYB của Brand và Cinema (approve / reject)
- [ ] Đẩy (push) thông tin phim mới lên nền tảng
- [ ] Quản lý danh mục thể loại phim
- [ ] Quản lý người dùng và phân quyền
- [ ] Xem audit log toàn hệ thống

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
- **Pháp lý:** Yêu cầu KYB (Know Your Business) trước khi rạp được phép bán vé trực tuyến
- **Thanh toán:** Chỉ hỗ trợ nội địa (VNPay, MoMo, ZaloPay) trong V1
- **Hủy vé:** V1 không hỗ trợ hủy vé sau khi thanh toán thành công
- **Offline:** Không có tích hợp POS hoặc máy bán vé tại quầy trong V1
