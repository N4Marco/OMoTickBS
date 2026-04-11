# User Flows — OMoTickBS

> Mỗi flow mô tả hành trình người dùng từ điểm bắt đầu đến điểm kết thúc, bao gồm **decision points** (◆) và **system actions** (⚙️).

---

## Flow 1: Guest Booking (Đặt vé không đăng nhập)

**Actor:** Khách vãng lai (P-01)  
**Entry point:** Trang chủ hoặc kết quả tìm kiếm  
**Exit point:** Email nhận được vé QR Code

```
[Trang chủ]
    │
    ▼
[Tìm kiếm phim]
  ├── Nhập tên phim / chọn rạp / chọn ngày
    │
    ▼
[Danh sách phim khớp]
    │
    ▼
[Chi tiết phim] → Xem trailer, mô tả, giới hạn tuổi
    │
    ▼
[Chọn suất chiếu] → Chọn ngày + giờ + rạp
    │
    ▼
[Sơ đồ ghế (Seat Map)]
    │
    ◆ Ghế còn trống?
    ├── KHÔNG → Thông báo "Đã hết ghế", quay về chọn suất chiếu
    └── CÓ
        │
        ▼
    [Chọn ghế] (tối đa 8)
        │
        ◆ Ghế COUPLE?
        ├── CÓ → Phải chọn theo cặp
        └── Bất kỳ
            │
            ▼
        [⚙️ Tạo Seat Hold — Redis TTL 15 phút]
            │
            ▼
        [Nhập thông tin] → Họ tên, Email, Số điện thoại
            │
            ◆ Thông tin hợp lệ?
            ├── KHÔNG → Hiển thị lỗi validation
            └── CÓ
                │
                ▼
            [Chọn phương thức thanh toán]
            VNPay / MoMo / ZaloPay
                │
                ▼
            [⚙️ Tạo Booking record — PENDING_PAYMENT]
                │
                ▼
            [Redirect đến Payment Gateway]
                │
                ◆ Countdown 15 phút — Hết giờ?
                ├── CÓ → ⚙️ Release seat hold; Booking → EXPIRED
                │         Thông báo "Hết thời gian giữ ghế"
                └── KHÔNG
                    │
                    ◆ Thanh toán thành công?
                    ├── KHÔNG → Booking → PAYMENT_FAILED
                    │           Release seat hold
                    │           Thông báo thất bại + nút "Thử lại"
                    └── CÓ
                        │
                        ▼
                    [⚙️ Webhook từ Gateway]
                        │
                        ▼
                    [⚙️ Booking → CONFIRMED]
                    [⚙️ Ghế → BOOKED]
                        │
                        ▼
                    [⚙️ Gửi email vé QR Code — Resend]
                        │
                        ▼
                    [Trang xác nhận đặt vé thành công]
                    "Vé đã gửi đến email của bạn"
```

**Hệ thống liên quan:** Redis (seat hold), PostgreSQL (booking), RabbitMQ (async confirm), Resend (email)

---

## Flow 2: Member Booking với Voucher (Đặt vé khi đăng nhập)

**Actor:** Thành viên đã đăng nhập (P-02)  
**Entry point:** Trang chọn suất chiếu  
**Exit point:** Email vé + điểm tích lũy được cộng

```
[Đã đăng nhập]
    │
    ▼
[Chọn suất chiếu] → Tương tự Guest đến bước Seat Map
    │
    ▼
[Sơ đồ ghế] → Chọn ghế
    │
    ▼
[⚙️ Tạo Seat Hold]
    │
    ▼
[Bước Checkout]
    ├── Thông tin cá nhân: tự điền từ profile
    ├── Hiển thị điểm hiện tại: "Bạn có 350 điểm"
    └── Voucher khả dụng:
        │
        ◆ Member chọn áp dụng voucher?
        ├── CÓ →
        │   ◆ Voucher còn hiệu lực?
        │   ├── KHÔNG → Thông báo "Voucher không hợp lệ"
        │   └── CÓ → Tính lại tổng tiền; Lock voucher tạm thời
        └── KHÔNG → Tiến hành thanh toán không giảm giá
            │
            ▼
        [Chọn phương thức thanh toán]
            │
            ▼
        [Redirect đến Payment Gateway]
            │
            ◆ Thanh toán thành công?
            ├── KHÔNG →
            │   ⚙️ Unlock voucher (giải phóng lock)
            │   Release seat hold
            └── CÓ →
                ▼
            [⚙️ Booking → CONFIRMED]
            [⚙️ Voucher → USED]
            [⚙️ Tích điểm loyalty: floor(total_paid / 10000) điểm]
                │
                ▼
            [⚙️ Gửi email vé QR Code]
                │
                ▼
            [Trang xác nhận]
            "Đặt vé thành công! Bạn vừa tích được X điểm."
```

---

## Flow 3: Brand + Cinema Onboarding & KYB

**Actor:** Đại diện Brand mới (sau khi liên hệ bán hàng với OMoTickBS team)  
**Entry point:** Trang đăng ký đối tác  
**Exit point:** Cinema ở trạng thái ACTIVE, sẵn sàng bán vé

```
[Trang đăng ký đối tác]
    │
    ▼
[Bước 1: Thông tin Brand]
  ├── Tên chuỗi rạp
  ├── Logo URL
  └── Thông tin đại diện (Brand Admin)
    │
    ▼
[Bước 2: Thông tin Rạp Chính (HQ Cinema)]
  ├── Tên rạp, địa chỉ, tỉnh/thành, tọa độ
  └── Thông tin Cinema Manager
    │
    ▼
[Bước 3: Upload Hồ sơ Pháp lý]
  ├── GPKD (mặt trước, mặt sau)
  ├── Hợp đồng thuê mặt bằng
  └── CCCD đại diện pháp lý (mặt trước, mặt sau)
    │
    ◆ Đủ tài liệu tối thiểu?
    ├── KHÔNG → Highlight tài liệu còn thiếu
    └── CÓ
        │
        ▼
    [⚙️ Tạo Brand + Cinema (PENDING) + Users]
    [⚙️ Files upload lên Cloudinary]
    [⚙️ Tạo KYB submission record]
    [⚙️ Gửi email xác nhận Brand Admin]
        │
        ▼
    [Dashboard Brand Admin]
    "Hồ sơ đang chờ duyệt" [PENDING]
        │
        ▼ (Phía Super Admin)
    [Super Admin nhận notification hồ sơ mới]
        │
        ▼
    [Super Admin mở hồ sơ — preview tài liệu]
        │
        ◆ Hồ sơ hợp lệ?
        ├── KHÔNG →
        │   Super Admin nhập lý do từ chối
        │   ⚙️ KYB → REJECTED; Cinema giữ PENDING
        │   ⚙️ Gửi email thông báo + lý do → Brand Admin
        │   Brand Admin có thể sửa và nộp lại (Flow lặp)
        │
        └── CÓ →
            ⚙️ KYB → VERIFIED
            ⚙️ Cinema → ACTIVE
            ⚙️ Ghi Audit Log
            ⚙️ Gửi email chúc mừng → Brand Admin
                │
                ▼
            [Brand Admin đăng nhập Dashboard]
            Rạp hiển thị ACTIVE — Sẵn sàng cấu hình và bán vé
```

---

## Flow 4: Movie Distribution Pipeline (Admin → Brand → Cinema)

**Actor:** Super Admin (P-05), Brand Admin (P-04), Cinema Manager (P-03)  
**Entry point:** Super Admin thêm phim mới  
**Exit point:** Suất chiếu hiển thị ra ngoài cho khách hàng đặt vé

```
[Super Admin — Movie Management]
    │
    ▼
[Thêm phim mới]
  ├── Metadata: tên, thể loại, thời lượng, giới hạn tuổi, mô tả
  ├── Media: poster URL, trailer URL
  └── Trạng thái: PUBLISHED
    │
    ▼
[⚙️ Phim xuất hiện trong Platform Catalog]
    │
    ▼ (Brand Admin thấy phim mới)

[Brand Admin — Catalog Management]
    │
    ▼
[Xem Platform Catalog] → Filter theo thể loại, độ tuổi
    │
    ◆ Muốn chiếu phim này?
    ├── KHÔNG → Bỏ qua
    └── CÓ
        │
        ▼
    [Pull phim về Brand Catalog]
    [⚙️ Tạo brand_movie liên kết]
        │
        ▼
    [Phân bổ cho cinema]
    Chọn 1..N cinema thuộc chuỗi
    [⚙️ Tạo cinema_movie liên kết]
        │
        ▼ (Cinema Manager của rạp được phân bổ thấy phim)

[Cinema Manager — Scheduling]
    │
    ▼
[Vào Lập Lịch Chiếu]
    │
    ▼
[Tạo Suất Chiếu Mới]
  ├── Chọn phim (từ danh sách được phân bổ)
  ├── Chọn phòng chiếu
  ├── Chọn ngày + giờ bắt đầu
  └── ⚙️ Hệ thống tự tính giờ kết thúc
    │
    ◆ Trùng phòng chiếu?
    ├── CÓ → Cảnh báo; Không cho lưu
    └── KHÔNG
        │
        ▼
    [⚙️ Tạo Screening record]
    [⚙️ Khởi tạo trạng thái ghế: tất cả = AVAILABLE]
        │
        ▼
    [Suất chiếu hiển thị ra ngoài trên trang Customer]
    Khách hàng có thể đặt vé
```

---

## Flow 5: Loyalty Point Redemption (Đổi điểm lấy voucher)

**Actor:** Thành viên (P-02)  
**Entry point:** Trang "Điểm & Voucher"  
**Exit point:** Voucher xuất hiện trong wallet, sẵn sàng dùng

```
[Trang "Điểm & Voucher"]
  Hiển thị: Số điểm hiện tại, lịch sử giao dịch điểm
    │
    ▼
[Bấm "Đổi Voucher"]
    │
    ▼
[Chọn mệnh giá]
  100pt = giảm 10.000 VNĐ
  200pt = giảm 20.000 VNĐ
  500pt = giảm 50.000 VNĐ
    │
    ◆ Đủ điểm?
    ├── KHÔNG → Thông báo "Bạn cần thêm X điểm để đổi mệnh giá này"
    └── CÓ
        │
        ▼
    [Xác nhận đổi]
        │
        ▼
    [⚙️ Trừ điểm từ loyalty_account]
    [⚙️ Ghi loyalty_transaction — DEBIT]
    [⚙️ Tạo voucher — hạn dùng 30 ngày]
        │
        ▼
    [Thông báo thành công]
    "Voucher XXXX-YYYY đã thêm vào ví của bạn"
    Điểm hiển thị cập nhật ngay
        │
        ▼  (Khi đặt vé sau)
    [Bước Checkout]
    Voucher tự gợi ý → Member áp dụng → Giảm giá
        │
        ▼
    [⚙️ Sau khi Booking CONFIRMED → Voucher → USED]
```

---

## Bảng tóm tắt Entry/Exit Points

| Flow | Actor | Trigger | Kết quả cuối |
|---|---|---|---|
| Flow 1 | Guest | Tìm phim muốn xem | Vé QR gửi email |
| Flow 2 | Member | Tìm phim + có voucher | Vé QR + điểm được cộng |
| Flow 3 | Brand Rep | Muốn gia nhập nền tảng | Cinema ACTIVE |
| Flow 4 | Admin/Brand/Cinema | Phim mới ra rạp | Suất chiếu online |
| Flow 5 | Member | Có đủ điểm tích lũy | Voucher trong wallet |
