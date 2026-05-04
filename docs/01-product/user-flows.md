# User Flows — OMoTickBS

> Mỗi flow mô tả hành trình người dùng từ điểm bắt đầu đến điểm kết thúc, bao gồm **decision points** (◆) và **system actions** (⚙️).
>
> **Quy ước ký hiệu:**
> - `◆` — Decision point (điểm rẽ nhánh)
> - `⚙️` — System action (hành động hệ thống tự động)
> - `[Màn hình]` — UI screen mà người dùng thấy
> - `→` — Luồng chính tiếp theo

---

## Mục lục

| Nhóm | Flow | UC liên quan |
|---|---|---|
| **A — Đặt vé (Booking)** 
| | A1: Guest Booking Journey | UC-001→002→003→004→006 |
| | A2: Member Booking + Voucher | UC-001→002→003→005→006 |
| | A3: Sau thanh toán — Guest Access Token | UC-006 (guest branch) |
| | A4: Guest Xem Lịch Sử + Gửi lại Vé | UC-007 + UC-008 (guest) |
| | A5: Member Xem Lịch Sử + Gửi lại Vé | UC-007 + UC-008 (member) |
| | A6: Đổi Điểm Lấy Voucher | UC-005 + loyalty |
| **B — Vận hành Rạp**
| | B1: Onboarding Phòng chiếu | UC-026 → UC-011 |
| | B2: Lập Lịch Chiếu Phim | UC-022 → UC-013 |
| | B3: Check-in Vé Tại Rạp | UC-016 |
| | B4: Quản lý Khuyến mãi | UC-014 |
| | B5: Xem Báo cáo Doanh thu | UC-015 |
| **C — Quản lý Chuỗi Rạp**
| | C1: Đăng ký Brand | UC-020 → UC-035 |
| | C2: Nộp Hồ sơ KYB Rạp mới | UC-023 → UC-032 |
| | C3: Phân phối Phim (Pull → Assign) | UC-021 → UC-022 |
| | C4: Quản lý Nhân sự | UC-024 + UC-029 |
| | C5: Thay đổi Rạp chính | UC-027 |
| | C6: Cấu hình Chính sách Vận hành | UC-028 |
| **D — Quản trị Nền tảng**
| | D1: Đẩy Phim lên Nền tảng | UC-031 |
| | D2: Duyệt Brand + KYB | UC-035 + UC-032 |
| | D3: Quản lý Người dùng & Audit | UC-033 + UC-034 |

---

## NHÓM A — ĐẶT VÉ (BOOKING)

---

## Flow A1: Guest Booking Journey

**Actor:** Khách vãng lai (P-01)
**UC liên quan:** UC-001, UC-002, UC-003, UC-004, UC-006
**Entry point:** Trang chủ
**Exit point:** Trang xác nhận + Email QR Code + Guest Access Token (15 phút)

```
[Trang chủ]
    │
    ▼
[Tìm kiếm phim — UC-001]
  Nhập: tên phim / rạp / tỉnh thành
  Filter: thể loại, ngày chiếu
    │
    ◆ Có kết quả?
    ├── KHÔNG → Hiển thị "Không tìm thấy" + gợi ý phim đang chiếu
    └── CÓ
        │
        ▼
    [Danh sách phim khớp]
        │
        ▼
    [Chi tiết phim — UC-002]
    Hiển thị: poster, thể loại, thời lượng, giới hạn tuổi, trailer URL
    Hiển thị: danh sách suất chiếu theo rạp
        │
        ◆ Có suất chiếu?
        ├── KHÔNG → Hiển thị nhãn "Sắp chiếu"
        └── CÓ
            │
            ▼
        [Chọn suất chiếu] → Chọn ngày + giờ + rạp
            │
            ▼
        [Sơ đồ ghế (Seat Map) — UC-003]
        Màu xanh: trống | Màu xám: đã đặt | Màu vàng: đang giữ
            │
            ◆ Chọn ghế (tối đa 8)
            ├── Ghế COUPLE → Bắt buộc chọn theo cặp (số chẵn)
            ├── Ghế bị hold bởi user khác → Báo lỗi, yêu cầu chọn lại
            └── Ghế hợp lệ
                │
                ▼
            [Hiển thị tổng tiền tạm tính]
            [Bấm "Đặt ghế"]
                │
                ◆ Validate quy tắc ghế (từ brand config — UC-028)
                ├── Vi phạm BLOCK_SINGLE_SEAT_IN_MIDDLE →
                │   Báo lỗi inline: "Lựa chọn ghế sẽ chừa lại 1 ghế trơ giữa hàng.
                │   Vui lòng chọn thêm hoặc bỏ bớt ghế."
                │   Highlight ghế bị cô lập trên sơ đồ (màu cam)
                ├── Vi phạm BLOCK_SINGLE_SEAT_AT_EDGE →
                │   Báo lỗi inline: "Lựa chọn ghế sẽ chừa lại 1 ghế đơn ở rìa hàng."
                └── Hợp lệ (hoặc config tắt / suất chiếu ít khách)
                    │
                    ▼
            [⚙️ Tạo Seat Hold — Redis, TTL từ brand config (mặc định 15 phút)]
                │
                ▼
            [Form thông tin khách — UC-004]
            Nhập: Họ tên, Email, Số điện thoại
                │
                ◆ Thông tin hợp lệ?
                ├── KHÔNG → Hiển thị lỗi validation inline
                └── CÓ
                    │
                    ▼
                [Chọn phương thức thanh toán]
                VNPay / MoMo / ZaloPay
                    │
                    ▼
                [Bấm "Xác nhận đặt vé"]
                    │
                    ◆ Seat hold còn hiệu lực?
                    ├── KHÔNG (hết TTL) → Báo lỗi "Hết thời gian giữ ghế"
                    │                     Quay về Sơ đồ ghế
                    └── CÓ
                        │
                        ▼
                    [⚙️ Tạo Booking record — PENDING_PAYMENT]
                        │
                        ▼
                    [Redirect đến Payment Gateway — UC-006]
                        │
                        ◆ Thanh toán thành công? (Webhook từ Gateway)
                        ├── KHÔNG / Timeout →
                        │   ⚙️ Booking → FAILED hoặc EXPIRED
                        │   ⚙️ Release seat hold
                        │   Hiển thị modal thất bại kèm lý do (KHÔNG chuyển trang)
                        │   Nút "Thử lại" → Quay về chọn phương thức thanh toán
                                └── CÓ (Webhook xác nhận thành công)
                            │
                            ⚠️  RACE CONDITION — Webhook là nguồn sự thật duy nhất:
                            Backend KHÔNG dùng Redis TTL để quyết định CONFIRMED/FAILED.
                            Dù TTL Redis vừa hết, nếu Webhook hợp lệ → vẫn CONFIRMED.
                            Flow: Webhook đến → Xác minh chữ ký → Check Booking.status
                            Nếu Booking vẫn PENDING_PAYMENT → CONFIRMED (ưu tiên tuyệt đối)
                            Nếu Booking đã EXPIRED (job tự động chạy trước) →
                              Backend tạo lại ghế BOOKED từ payment_id, vé vẫn hợp lệ,
                              ghi alert vào audit log để kế toán đối soát thủ công.
                            │
                            ▼
                        [⚙️ Xác minh chữ ký webhook]
                        [⚙️ Booking → CONFIRMED]
                        [⚙️ Ghế → BOOKED]
                        [⚙️ Tạo Guest Access Token (JWT ngắn hạn 15 phút)]
                        [⚙️ Gửi email vé + QR Code — Resend]
                            │
                            ▼
                        [Redirect: /booking/success?accessToken=...]
                        Trang xác nhận: chi tiết vé + QR Code
                        "Vé đã gửi đến email. Lưu QR để vào rạp."
```

**Hệ thống liên quan:** Redis (seat hold), PostgreSQL (booking), Resend (email), Payment Gateway webhook

---

## Flow A2: Member Booking + Voucher

**Actor:** Thành viên đã đăng nhập (P-02)
**UC liên quan:** UC-001, UC-002, UC-003, UC-005, UC-006
**Entry point:** Trang chủ (đã đăng nhập)
**Exit point:** Trang xác nhận + Email QR Code + Điểm tích lũy được cộng

```
[Đã đăng nhập — Trang chủ]
    │
    ▼
[Tìm kiếm → Chi tiết phim → Chọn suất chiếu]
(Tương tự Flow A1 đến bước chọn ghế)
    │
    ▼
[Sơ đồ ghế — UC-003]
Chọn ghế (tối đa từ brand config, mặc định 8)
    │
    ◆ Validate quy tắc ghế (từ brand config — UC-028)
    ├── Vi phạm BLOCK_SINGLE_SEAT_IN_MIDDLE →
    │   Báo lỗi inline: "Lựa chọn sẽ chừa 1 ghế trơ giữa hàng."
    │   Highlight ghế bị cô lập (màu cam)
    ├── Vi phạm BLOCK_SINGLE_SEAT_AT_EDGE →
    │   Báo lỗi inline: "Lựa chọn sẽ chừa 1 ghế đơn ở rìa hàng."
    └── Hợp lệ
        │
        ▼
[⚙️ Tạo Seat Hold — Redis, TTL theo brand config]
    │
    ▼
[Bước Checkout — UC-005]
  ├── Thông tin cá nhân: tự điền từ profile (có thể chỉnh sửa)
  ├── Điểm hiện tại: "Bạn đang có X điểm"
  └── Voucher khả dụng: danh sách voucher trong wallet
        │
        ◆ Member chọn áp dụng voucher?
        ├── CÓ →
        │   ◆ Voucher còn hiệu lực và đủ điều kiện?
        │   ├── KHÔNG → Thông báo inline "Voucher không hợp lệ hoặc hết hạn"
        │   │           Cho phép tiếp tục không dùng voucher
        │   └── CÓ →
        │       ⚙️ Lock voucher tạm thời
        │       Tính lại tổng tiền sau giảm giá
        └── KHÔNG → Tiếp tục không giảm giá
            │
            ▼
        [Chọn phương thức thanh toán]
        VNPay / MoMo / ZaloPay
            │
            ▼
        [Bấm "Xác nhận đặt vé"]
            │
            ◆ Seat hold còn hiệu lực?
            ├── KHÔNG → Báo lỗi; ⚙️ Unlock voucher; Quay về Sơ đồ ghế
            └── CÓ
                │
                ▼
            [⚙️ Tạo Booking record — PENDING_PAYMENT]
            (Ghi nhận voucher_id nếu có)
                │
                ▼
            [Redirect đến Payment Gateway — UC-006]
                │
                ◆ Thanh toán thành công?
                ├── KHÔNG →
                │   ⚙️ Booking → FAILED
                │   ⚙️ Unlock voucher
                │   ⚙️ Release seat hold
                │   Hiển thị modal thất bại kèm lý do (KHÔNG chuyển trang)
                └── CÓ
                    │
                    ▼
                [⚙️ Xác minh chữ ký webhook]
                [⚙️ Booking → CONFIRMED]
                [⚙️ Ghế → BOOKED]
                [⚙️ Voucher → USED (nếu có áp dụng)]
                [⚙️ Tích điểm loyalty: floor(total_paid / 10000) điểm]
                [⚙️ Gửi email vé + QR Code — Resend]
                    │
                    ▼
                [Trang xác nhận]
                "Đặt vé thành công! Bạn vừa tích được X điểm."
                Hiển thị: chi tiết vé + QR Code + tổng điểm mới
```

---

## Flow A3: Sau Thanh toán — Guest Access Token

**Actor:** Khách vãng lai (P-01) sau khi thanh toán thành công
**UC liên quan:** UC-006 (guest branch), UC-007
**Entry point:** Redirect từ Gateway về `/booking/success?accessToken=...`
**Exit point:** Guest thoát trang hoặc token hết hạn

```
[Redirect: /booking/success?accessToken=...]
    │
    ◆ Token hợp lệ và chưa hết hạn (15 phút)?
    ├── KHÔNG → Hiển thị màn hình "Phiên xem vé đã hết hạn"
    │           Hướng dẫn: Dùng email + OTP để xem lại tại trang Lịch sử vé
    └── CÓ
        │
        ▼
    [⚙️ Gọi API xem chi tiết booking bằng accessToken]
        │
        ▼
    [Trang xác nhận booking — Guest View]
    Hiển thị: tên phim, rạp, phòng, ghế, giờ chiếu, tổng tiền, QR Code
        │
        ◆ Guest muốn gửi lại vé?
        ├── CÓ → Bấm "Gửi lại vé qua email"
        │       ⚙️ Validate: suất chiếu chưa qua → Gửi email
        │       Thông báo "Đã gửi lại vé đến email của bạn"
        └── KHÔNG → Thoát trang
            │
            ▼
        [Token hết hạn sau 15 phút]
        Muốn xem lại → Flow A4 (OTP)
```

---

## Flow A4: Guest Xem Lịch Sử + Gửi lại Vé (OTP)

**Actor:** Khách vãng lai (P-01)
**UC liên quan:** UC-007 (guest), UC-008 (guest)
**Entry point:** Trang "Lịch sử vé"
**Exit point:** Danh sách vé hiển thị / Vé được gửi lại email

```
[Trang "Lịch sử vé"]
    │
    ▼
[Form xác thực — UC-007 Guest]
  ├── Input: Email
  └── Input: Mã OTP + Nút "Gửi OTP"
        │
        ▼
    [Bấm "Gửi OTP"]
        │
        ▼
    [⚙️ Hệ thống gửi OTP đến email]
    Nút "Gửi lại" countdown 60 giây
        │
        ◆ Nhập OTP
        ├── SAI → Hiển thị lỗi inline "Mã OTP không đúng"
        │         Có thể thử lại hoặc chờ gửi lại
        └── ĐÚNG
            │
            ▼
        [⚙️ Truy vấn danh sách booking theo email]
            │
            ▼
        [Danh sách vé hiển thị bên dưới form]
        Thông tin mỗi item: tên phim, rạp, giờ chiếu, trạng thái, nút "Gửi lại"
            │
            ◆ Bấm "Gửi lại" trên 1 vé — UC-008
            ├── ⚙️ Validate: suất chiếu đã qua?
            │   ├── ĐÃ QUA → Thông báo "Không thể gửi lại vé đã chiếu"
            │   └── CHƯA QUA / ĐANG CHIẾU →
            │       ⚙️ Gửi email vé + QR Code
            │       Thông báo "Đã gửi lại vé đến email"
            └── Không thao tác → Kết thúc
```

---

## Flow A5: Member Xem Lịch Sử + Gửi lại Vé

**Actor:** Thành viên đã đăng nhập (P-02)
**UC liên quan:** UC-007 (member), UC-008 (member)
**Entry point:** Trang "Lịch sử vé" (đã đăng nhập)
**Exit point:** Vé hiển thị / QR tái hiển thị / Email được gửi lại

```
[Trang "Lịch sử vé" — Đã đăng nhập]
    │
    ▼
[⚙️ Tự động tải danh sách booking của tài khoản]
    │
    ▼
[Danh sách vé]
Thông tin mỗi item: tên phim, rạp, phòng, ghế, giờ, trạng thái (CONFIRMED / FAILED / EXPIRED)
    │
    ◆ Chọn xem chi tiết 1 vé
    │
    ▼
[Chi tiết vé]
Hiển thị: QR Code (tái hiển thị), thông tin đầy đủ suất chiếu
    │
    ◆ Bấm "Gửi lại vé" — UC-008
    ├── ⚙️ Validate: suất chiếu đã qua?
    │   ├── ĐÃ QUA → Thông báo "Không thể gửi lại vé đã chiếu"
    │   └── CHƯA QUA / ĐANG CHIẾU →
    │       ⚙️ Gửi email vé + QR Code
    │       Thông báo "Đã gửi lại vé đến email"
    └── Không thao tác → Quay lại danh sách
```

---

## Flow A6: Đổi Điểm Lấy Voucher

**Actor:** Thành viên (P-02)
**UC liên quan:** Loyalty system — UC-005
**Entry point:** Trang "Điểm & Voucher"
**Exit point:** Voucher trong wallet, sẵn sàng dùng ở checkout

```
[Trang "Điểm & Voucher"]
Hiển thị: Tổng điểm hiện tại, lịch sử giao dịch điểm
    │
    ▼
[Bấm "Đổi Voucher"]
    │
    ▼
[Chọn mệnh giá]
  100 điểm = giảm 10.000 VNĐ
  200 điểm = giảm 20.000 VNĐ
  500 điểm = giảm 50.000 VNĐ
    │
    ◆ Đủ điểm?
    ├── KHÔNG → Thông báo "Cần thêm X điểm để đổi mệnh giá này"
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
    "Voucher đã thêm vào ví. Dùng được trong 30 ngày."
    Điểm hiển thị cập nhật ngay
        │
        ▼ (Khi đặt vé tiếp theo — Flow A2)
    Voucher tự gợi ý tại bước Checkout
```

---

## NHÓM B — VẬN HÀNH RẠP (CINEMA OPERATIONS)

---

## Flow B1: Onboarding Phòng chiếu

**Actor:** Brand Admin (P-04), Cinema Manager (P-03)
**UC liên quan:** UC-026, UC-011
**Entry point:** Sau khi Cinema được tạo (DRAFT/PENDING/ACTIVE)
**Exit point:** Phòng chiếu sẵn sàng để lập lịch

```
[Cinema vừa được tạo]
    │
    ▼
[Khai báo Hạ tầng Chuẩn — UC-026]
    │
    ▼
[Bước 1: Định nghĩa Loại phòng]
Chọn từ template của Brand hoặc tạo mới
Ví dụ: 5 phòng Standard, 2 phòng IMAX, 1 phòng Gold Class
    │
    ▼
[Bước 2: Định nghĩa Loại ghế]
Khai báo các loại ghế cho cinema:
Standard, VIP, Sweetbox, Bed, ...
    │
    ▼
[Bước 3: Thiết lập Bảng giá cơ sở (Base Price)]
Quy định giá gốc theo: Loại ghế × Loại phòng
(Mỗi chi nhánh có thể có giá khác nhau theo tỉnh/thành)
    │
    ▼
[⚙️ Lưu cấu hình hạ tầng]
    │
    ▼
[Tạo Phòng chiếu cụ thể — UC-011]
Vào: Quản lý Phòng → Thêm phòng
    │
    ▼
[Nhập thông tin phòng]
  ├── Tên phòng, sức chứa dự kiến
  ├── Loại phòng (từ danh mục UC-026)
  ├── Số hàng, số cột
    │
    ▼
[Vẽ sơ đồ ghế]
  ├── Map loại ghế vào từng vị trí (hàng · cột)
  ├── Đánh dấu ô trống: lối đi (aisle)
  └── Đánh dấu xám đậm: ghế hỏng + nhập lý do hiển thị cho khách
    │
    ▼
[⚙️ Hệ thống tự tính tổng sức chứa từ sơ đồ]
    │
    ◆ Loại phòng / ghế cần không có trong danh mục?
    ├── CÓ →
    │   ◆ Actor có quyền cập nhật danh mục không?
    │   ├── CÓ (Brand Admin hoặc Manager được gán quyền) → Cập nhật tại UC-026
    │   └── KHÔNG → Yêu cầu Brand Admin cập nhật
    └── KHÔNG
        │
        ▼
    [Lưu phòng chiếu]
    [⚙️ Ghế được liên kết với Base Price từ Brand]
        │
        ▼
    [Phòng chiếu sẵn sàng cho lập lịch — UC-013]
```

---

## Flow B2: Lập Lịch Chiếu Phim

**Actor:** Cinema Manager (P-03)
**UC liên quan:** UC-022, UC-013
**Entry point:** Màn hình Lập lịch chiếu
**Exit point:** Suất chiếu online, ghế trạng thái AVAILABLE

```
[Màn hình Lập lịch chiếu — UC-013]
    │
    ▼
[Chọn ngày cần lập lịch]
    │
    ▼
[Chọn Phim]
⚙️ Hệ thống chỉ hiển thị phim có trạng thái ASSIGNED
   tại rạp trong khoảng thời gian đó (từ UC-022)
    │
    ▼
[Quota Tracker hiển thị]
"Phim A: Đã lập 0/5 suất yêu cầu hôm nay"
Ghi chú/chỉ thị đặc biệt từ Brand Admin (nếu có)
    │
    ▼
[Chọn Phòng chiếu]
⚙️ Hệ thống lọc phòng phù hợp yêu cầu Brand (nếu có)
    │
    ▼
[Chọn Giờ bắt đầu]
    │
    ▼
[⚙️ Hệ thống tự tính giờ kết thúc]
= Giờ bắt đầu + thời lượng phim + CLEANING_BUFFER_TIME (từ brand config)
UI hiển thị: "Phòng giải phóng lúc [giờ kết thúc thực + buffer]"
Timeline của phòng chiếu trên Dashboard tô màu vùng buffer bằng màu xám nhạt
để Manager nhìn trực quan, tránh lập lịch quá sát gây ảnh hưởng trải nghiệm khách.
    │
    ◆ Trùng phòng / trùng giờ?
    ├── CÓ → Cảnh báo xung đột; Không cho lưu
    │         Manager chọn lại giờ hoặc phòng
    └── KHÔNG
        │
        ◆ Lập ít hơn min_showtimes_per_day?
        ├── CÓ → Cảnh báo thiếu chỉ tiêu (không block, chỉ cảnh báo)
        └── KHÔNG
            │
            ▼
        [Lưu suất chiếu]
        [⚙️ Tạo Screening record]
        [⚙️ Khởi tạo tất cả ghế → AVAILABLE]
            │
            ▼
        [Suất chiếu hiển thị trên trang khách hàng]
        Khách hàng có thể tìm kiếm và đặt vé
```

---

## Flow B3: Check-in Vé Tại Rạp

**Actor:** Nhân viên bán vé (P-07)
**UC liên quan:** UC-016
**Entry point:** Khách hàng đến quầy với QR Code hoặc Booking ID
**Exit point:** Vé vật lý in ra, khách vào phòng chiếu

```
[Màn hình Check-in — Staff App/Web]
    │
    ▼
[Nhân viên quét QR Code hoặc nhập Booking ID thủ công]
    │
    ▼
[⚙️ Hệ thống tra cứu booking]
    │
    ◆ Trạng thái vé?
    ├── Không phải CONFIRMED →
    │   Hiển thị trạng thái thực tế (EXPIRED / FAILED / ...)
    │   Báo đỏ: không thể check-in
    ├── CHECKED_IN rồi →
    │   Báo đỏ: "Vé đã sử dụng lúc [giờ] bởi NV [tên]"
    │   Ngăn gian lận
    ├── Vé thuộc rạp khác →
    │   Báo lỗi: "Vé không thuộc chi nhánh này"
    └── CONFIRMED + đúng rạp + suất chưa/đang chiếu
        │
        ▼
    [Hiển thị chi tiết booking]
    Tên phim, Phòng, Số ghế, Tổng tiền
        │
        ▼
    [Nhân viên bấm "Xác nhận Check-in"]
        │
        ▼
    [⚙️ Booking → CHECKED_IN]
    [⚙️ Ghi nhận staff_id + timestamp]
        │
        ▼
    [⚙️ Lệnh in gửi đến máy in nhiệt]
        │
        ◆ Máy in phản hồi thành công?
        ├── KHÔNG (hết giấy / kẹt giấy / mất kết nối) →
        │   Hiển thị cảnh báo: "Máy in gặp sự cố. Vé đã check-in hợp lệ."
        │   Hiển thị nút "In lại" (Reprint)
        │   ◆ Nhân viên bấm "In lại"
        │   ├── ⚙️ Gửi lại lệnh in (KHÔNG thay đổi CHECKED_IN)
        │   │   Booking.status vẫn giữ nguyên CHECKED_IN
        │   └── Có thể In lại nhiều lần cho đến khi thành công
        └── CÓ
            │
            ▼
    [Vé vật lý in ra — Khách vào phòng chiếu]
    Dữ liệu ghi nhận vào báo cáo UC-015
```

---

## Flow B4: Quản lý Khuyến mãi

**Actor:** Brand Admin (P-04) — Tạo trực tiếp; Cinema Manager (P-03) — Đề xuất
**UC liên quan:** UC-014
**Entry point:** Màn hình Quản lý Marketing
**Exit point:** Khuyến mãi có hiệu lực / Đề xuất được xử lý

```
─── NHÁNH 1: Brand Admin tạo khuyến mãi trực tiếp ───

[Brand Admin — Quản lý Marketing Tổng]
    │
    ▼
[Tạo khuyến mãi]
  ├── Nội dung: mức giảm, phim áp dụng, loại ghế
  ├── Phạm vi (Scope): chọn tất cả rạp hoặc tick từng rạp
  └── Thời gian hiệu lực
    │
    ▼
[Kích hoạt trực tiếp]
[⚙️ Khuyến mãi → ACTIVE — áp dụng ngay tại các rạp chỉ định]
[⚙️ Ghi Audit Log: ai tạo, ai duyệt, thời điểm]


─── NHÁNH 2: Cinema Manager đề xuất khuyến mãi ───

[Cinema Manager — Đề xuất Khuyến mãi Local]
    │
    ◆ Brand Admin bật allow_cinema_promotion?
    ├── TẮT → Nút "Tạo khuyến mãi" ẩn / vô hiệu hóa
    └── BẬT
        │
        ▼
    [Nhập thông tin đề xuất]
      ├── Nội dung khuyến mãi
      └── Lý do đề xuất (ví dụ: "Khai trương TTTM cạnh rạp")
        │
        ▼
    [⚙️ Lưu khuyến mãi — PENDING]
        │
        ▼
    [Brand Admin nhận thông báo]
        │
        ◆ Brand Admin xem xét
        ├── APPROVE →
        │   ⚙️ Khuyến mãi → ACTIVE
        │   ⚙️ Ghi Audit Log
        │   Cinema Manager thấy trạng thái: APPROVED
        └── REJECT →
            ⚙️ Khuyến mãi → REJECTED kèm lý do
            Cinema Manager thấy trạng thái: REJECTED + lý do
```

---

## Flow B5: Xem Báo cáo Doanh thu

**Actor:** Cinema Manager (P-03), Brand Admin (P-04)
**UC liên quan:** UC-015
**Entry point:** Dashboard báo cáo
**Exit point:** Báo cáo hiển thị / Xuất file

```
[Dashboard Báo cáo]
    │
    ▼
[Chọn phạm vi và thời gian]
  ├── Cinema Manager: chỉ thấy dữ liệu rạp mình quản lý
  └── Brand Admin: chọn xem tổng chuỗi hoặc lọc từng chi nhánh
    │
    ▼
[Tầng 1 — Counter Cards]
  ├── Tổng doanh thu (Gross Revenue)
  ├── Tổng số vé đã xuất
  ├── Tỷ lệ lấp đầy trung bình (Occupancy Rate)
  └── Phim ăn khách nhất trong kỳ
    │
    ▼
[Tầng 2 — Bảng chi tiết suất chiếu]
"Phim A — 19:00 — Phòng 1 — Lấp đầy 85% — Doanh thu: 5.500.000đ"
    │
    ▼
[Breakdown theo chiều dọc]
  ├── Theo phim: so sánh doanh thu vs. chỉ tiêu (UC-022)
  ├── Theo loại phòng: IMAX vs. Standard
  ├── Theo loại ghế: VIP vs. Standard
  └── Theo phương thức thanh toán: VNPay / MoMo / ZaloPay (đối soát)
    │
    ◆ Xuất báo cáo?
    ├── CÓ → Chọn định dạng Excel / PDF → Tải về
    └── KHÔNG → Kết thúc
```

---

## NHÓM C — QUẢN LÝ CHUỖI RẠP (BRAND MANAGEMENT)

---

## Flow C1: Đăng ký Brand → Duyệt Brand

**Actor:** User đã đăng nhập (muốn trở thành Brand Admin), Super Admin (P-05)
**UC liên quan:** UC-020, UC-035
**Entry point:** Dashboard sau đăng nhập — CTA "Đăng ký Brand"
**Exit point:** Brand `ACTIVE`, tài khoản được nâng quyền `BRAND_ADMIN`

```
[Dashboard sau đăng nhập]
    │
    ▼
[CTA "Đăng ký Brand" — UC-020]
    │
    ◆ User đã có hồ sơ Brand PENDING?
    ├── CÓ → Điều hướng sang trang trạng thái hồ sơ hiện tại
    └── KHÔNG
        │
        ▼
    [Form đăng ký Brand — 3 phần]
      ├── Phần 1: Thông tin Brand (tên, chính sách pháp lý, ...)
      ├── Phần 2: Tài liệu minh chứng (upload Cloudinary)
      └── Phần 3: Điều khoản + ô tick xác nhận
        │
        ◆ Tên Brand trùng?
        ├── CÓ → Hiển thị lỗi inline, block cho đến khi đổi tên
        └── KHÔNG
            │
            ◆ Dữ liệu hợp lệ + đã tick điều khoản?
            ├── KHÔNG → Hiển thị lỗi inline, giữ user ở form
            └── CÓ
                │
                ▼
            [⚙️ Tạo hồ sơ Brand — status: PENDING, owner_id: user]
            [⚙️ Đưa vào queue duyệt của Super Admin]
                │
                ▼
            [Trang xác nhận + giới thiệu cài đặt sớm]
            Nút: "Cấu hình hạ tầng ngay" → UC-026
                │
                ▼ ─── (Phía Super Admin — UC-035) ───
            [Super Admin — Queue duyệt Brand]
                │
                ▼
            [Xem hồ sơ: Thông tin Brand + Tài liệu minh chứng]
                │
                ◆ Hồ sơ hợp lệ?
                ├── KHÔNG →
                │   [Nhập lý do từ chối]
                │   [⚙️ Brand → REJECTED]
                │   [⚙️ Gửi phản hồi cho user]
                │   User có thể chuẩn bị và gửi lại hồ sơ mới
                └── CÓ →
                    [⚙️ Brand → ACTIVE]
                    [⚙️ Gán role BRAND_ADMIN cho owner_id]
                    [⚙️ Ghi Audit Log]
                    [⚙️ Gửi email thông báo duyệt]
                        │
                        ▼
                    [User đăng nhập lại]
                    Tài khoản cũ, có thêm quyền Brand Admin
                    Truy cập Brand Dashboard: quản lý rạp, phim, doanh thu
```

---

## Flow C2: Nộp Hồ sơ KYB Rạp mới → Duyệt KYB

**Actor:** Brand Admin (P-04), Super Admin (P-05)
**UC liên quan:** UC-023, UC-032
**Entry point:** Quản lý Rạp → Thêm rạp mới
**Exit point:** Cinema `ACTIVE`, sẵn sàng cấu hình và lập lịch

```
[Quản lý Rạp — UC-023]
    │
    ▼
[Bấm "Thêm rạp mới"]
    │
    ▼
[Nhập thông tin rạp]
  ├── Tên rạp, địa chỉ, tỉnh/thành, tọa độ GPS, hotline
  └── Upload hồ sơ pháp lý (Cloudinary)
    │
    ▼
[Gửi hồ sơ]
[⚙️ Cinema → PENDING]
[⚙️ Tự động gán cờ is_primary nếu là rạp đầu tiên của Brand]
[⚙️ Đưa vào queue duyệt KYB của Super Admin]
    │
    ▼
[Trang xác nhận + giới thiệu cài đặt sớm]
Nút: "Cấu hình hạ tầng ngay" → UC-026
    │
    ▼ ─── (Phía Super Admin — UC-032) ───
[Super Admin — Queue duyệt KYB]
    │
    ▼
[Xem hồ sơ: thông tin rạp + preview tài liệu (Cloudinary viewer)]
    │
    ◆ Đánh giá hồ sơ
    ├── KHÔNG HỢP LỆ →
    │   [Nhập lý do từ chối]
    │   [⚙️ KYB → REJECTED; Cinema giữ nguyên PENDING]
    │   [⚙️ Gửi email phản hồi cho Brand Admin]
    │   Brand Admin sửa và nộp lại → tạo version mới KYB → PENDING
    │
    ├── DUYỆT TỪNG PHẦN (Infra-only Approval) →
    │   Dùng khi: thông tin rạp + địa điểm hợp lệ,
    │   nhưng giấy phép PCCC / giấy phép kinh doanh chưa đầy đủ.
    │   [Nhập ghi chú: "Cần bổ sung giấy phép PCCC trước khi mở bán"]
    │   [⚙️ KYB → CONDITIONALLY_APPROVED]
    │   [⚙️ Cinema → INFRA_READY (trạng thái trung gian)]
    │   [⚙️ Gửi email thông báo: rạp được phép cấu hình hạ tầng, chưa bán vé]
    │   Brand Admin và Cinema Manager có thể:
    │     ✅ Cấu hình phòng chiếu (UC-026, UC-011)
    │     ✅ Nhập nhân sự (UC-024, UC-029)
    │     ❌ Chưa tạo suất chiếu (UC-013 bị khóa)
    │     ❌ Khách hàng chưa thấy rạp trên trang tìm kiếm
    │   Brand Admin nộp bổ sung giấy tờ → KYB quay về PENDING (version mới)
    │   Super Admin duyệt lần cuối →
    │     [⚙️ KYB → VERIFIED; Cinema → ACTIVE]
    │
    └── HỢP LỆ TOÀN PHẦN →
        [⚙️ KYB → VERIFIED; Cinema → ACTIVE]
        [⚙️ Ghi Audit Log]
        [⚙️ Gửi email thông báo cho Brand Admin]
            │
            ▼
        [Cinema ACTIVE — sẵn sàng lập lịch và bán vé]
        Brand Admin có thể phân bổ phim (UC-022)
        Cinema Manager có thể tạo phòng (UC-011) và suất chiếu (UC-013)
```

---

## Flow C3: Phân phối Phim (Pull → Assign → Schedule)

**Actor:** Super Admin (P-05), Brand Admin (P-04), Cinema Manager (P-03)
**UC liên quan:** UC-031, UC-021, UC-022, UC-013
**Entry point:** Super Admin thêm phim
**Exit point:** Suất chiếu hiển thị ra ngoài cho khách đặt vé

```
─── TẦNG 1: Super Admin đẩy phim — UC-031 ───

[Super Admin — Quản lý Phim]
    │
    ▼
[Thêm phim mới]
  ├── Metadata: tên, thể loại, thời lượng, ngôn ngữ, giới hạn tuổi, mô tả
  └── Media: poster URL, trailer URL
    │
    ▼
[⚙️ Phim → PUBLISHED]
[⚙️ Phim xuất hiện trong Platform Catalog]


─── TẦNG 2: Brand Admin pull phim — UC-021 ───

[Brand Admin — Danh mục Phim]
    │
    ▼
[Tab "Catalog Nền tảng"]
Xem danh sách phim chưa pull về Brand
    │
    ◆ Muốn chiếu phim này?
    ├── KHÔNG → Bỏ qua
    └── CÓ → Bấm "Pull về danh mục"
        │
        ▼
    [⚙️ Tạo liên kết brand_movie]
    Phim xuất hiện trong danh mục Brand


─── TẦNG 3: Phân bổ cho Cinema — UC-022 ───

[Hướng A: Phim → Rạp]
    │
    ▼
[Chọn phim trong Brand Catalog → "Phân bổ cho rạp"]
Chọn 1..N cinema; Thiết lập chỉ tiêu:
  ├── Thời gian: từ ngày... đến ngày...
  ├── Suất tối thiểu/ngày: X suất
  └── Ghi chú đặc biệt cho Cinema Manager
[⚙️ Tạo movie_cinema_assignment — ASSIGNED]

[Hướng B: Rạp → Phim]
    │
    ▼
[Vào chi tiết rạp → Tab "Phim chưa phân bổ"]
Thấy phim Brand chưa giao cho rạp này
Bấm "Giao ngay" → Modal phân bổ → Thiết lập chỉ tiêu
[⚙️ Tạo movie_cinema_assignment — ASSIGNED]

    │
    ▼
[⚙️ Cinema Manager nhận thông báo "Nhiệm vụ lập lịch mới"]


─── TẦNG 4: Cinema Manager lập lịch — UC-013 ───

(Xem Flow B2)
    │
    ▼
[⚙️ Suất chiếu → AVAILABLE]
[Khách hàng thấy suất chiếu trên trang tìm kiếm]
```

---

## Flow C4: Quản lý Nhân sự

**Actor:** Brand Admin (P-04), Cinema Manager (P-03) (nếu được Brand gán quyền)
**UC liên quan:** UC-024, UC-029
**Entry point:** Quản lý Nhân sự
**Exit point:** Tài khoản Manager / Staff được tạo, kích hoạt hoặc khóa

```
─── Tạo Cinema Manager — UC-024 ───

[Brand Admin — Quản lý Nhân sự]
    │
    ▼
[Thêm Manager]
  ├── Họ tên, Email, Số điện thoại
  └── Gán Scope: chọn rạp cụ thể trong Brand
    │
    ▼
[⚙️ Gửi email kích hoạt / mật khẩu tạm thời]
[⚙️ Ghi log: brand_id, cinema_id, người tạo]
    │
    ▼
[Manager kích hoạt tài khoản và đăng nhập]
Chỉ thấy và thao tác trên dữ liệu rạp được gán


─── Tạo Ticket Staff — UC-029 ───

    ◆ Cinema Manager có quyền tạo Staff không? (từ brand config UC-028)
    ├── KHÔNG → Nút ẩn / báo lỗi phân quyền
    └── CÓ
        │
        ▼
    [Nhập thông tin nhân viên: Họ tên, Username/Email, Mã nhân viên]
    [⚙️ Tự động gán Role TICKET_STAFF + Scope rạp hiện hành]
    [⚙️ Status → ACTIVE]


─── Khóa / Mở khóa tài khoản ───

[Brand Admin tìm Manager/Staff trong danh sách]
    │
    ▼
[Chọn "Khóa tài khoản"]
    │
    ▼
[⚙️ is_active → false]
[⚙️ Revoke tất cả JWT session hiện tại]
[⚙️ Ghi log]


─── Reset mật khẩu ───

[Brand Admin chọn "Gửi link reset mật khẩu"]
[⚙️ Gửi email link reset đến Manager]
```

---

## Flow C5: Thay đổi Rạp chính

**Actor:** Brand Admin (P-04)
**UC liên quan:** UC-027
**Entry point:** Quản lý Rạp
**Exit point:** Cờ `is_primary` được hoán đổi

```
[Quản lý Rạp]
    │
    ▼
[Danh sách rạp — nhãn "Primary" hiển thị tại rạp hiện tại]
    │
    ▼
[Chọn rạp mới → Bấm "Thiết lập làm Rạp chính"]
    │
    ▼
[⚙️ Hiển thị cảnh báo]
"Các thiết lập mặc định (template) sẽ lấy từ rạp mới kể từ thời điểm này"
    │
    ◆ User xác nhận?
    ├── KHÔNG → Hủy
    └── CÓ
        │
        ▼
    [⚙️ Transaction:]
      ├── Rạp cũ: is_primary → false
      └── Rạp mới: is_primary → true
    [⚙️ Ghi Audit Log]
        │
        ▼
    [⚙️ So sánh cấu hình hạ tầng rạp cũ vs. rạp mới]
    (Loại phòng, Loại ghế, Bảng giá cơ sở)
        │
        ◆ Cấu hình hạ tầng khác nhau?
        ├── CÓ →
        │   Hiển thị banner cảnh báo (không block):
        │   "Rạp [tên] có cấu hình loại phòng / bảng giá khác rạp chính cũ.
        │   Các Template giá vé đang áp dụng cho chuỗi có thể không còn chính xác.
        │   Khuyến nghị: Vào [Cấu hình hạ tầng] để cập nhật lại bảng giá cơ sở
        │   và đồng bộ với thực tế của rạp chính mới."
        │   Nút: "Đi đến Cấu hình hạ tầng" (UC-026)
        └── KHÔNG → Không hiển thị cảnh báo
            │
            ▼
    [Danh sách rạp cập nhật nhãn "Primary"]
```

---

## Flow C6: Cấu hình Chính sách Vận hành

**Actor:** Brand Admin (P-04)
**UC liên quan:** UC-028
**Entry point:** Global Settings Drawer / Contextual Modal
**Exit point:** Tham số mới áp dụng cho toàn chuỗi từ ngày hôm sau

```
[Mở Panel Cấu hình — từ bất kỳ màn hình quản trị nào]
    │
    ▼
[Danh sách tham số vận hành với giá trị hiện tại]
  ├── SEAT_HOLD_TTL (mặc định 15 phút)
  ├── MAX_SEATS_PER_ORDER (mặc định 8)
  ├── BLOCK_SINGLE_SEAT_AT_EDGE (boolean)
  ├── BLOCK_SINGLE_SEAT_IN_MIDDLE (boolean)
  ├── IGNORE_BLOCK_WHEN_OCCUPANCY_LESS_THAN (% hoặc số ghế)
  ├── IGNORE_RULE_BEFORE_SHOWTIME (phút)
  ├── SEAT_TYPE_ROW_EXEMPT (mảng loại ghế không áp dụng rule)
  ├── CLEANING_BUFFER_TIME (phút)
  └── AUTO_APPROVE_PROMOTION (boolean)
    │
    ▼
[Brand Admin chỉnh sửa giá trị]
    │
    ◆ Xác nhận áp dụng?
    ├── Khôi phục mặc định → "Reset to System Default"
    │   [⚙️ Ghi lại giá trị mặc định hệ thống]
    └── Áp dụng →
        [⚙️ Lưu vào bảng brand_configs]
        [⚙️ Áp dụng kể từ ngày hôm sau cho toàn chuỗi]
        Thông báo: "Cài đặt sẽ có hiệu lực từ ngày mai"
```

---

## NHÓM D — QUẢN TRỊ NỀN TẢNG (SUPER ADMIN)

---

## Flow D1: Đẩy Phim lên Nền tảng

**Actor:** Super Admin (P-05)
**UC liên quan:** UC-031
**Entry point:** Quản lý Phim
**Exit point:** Phim `PUBLISHED` trong Platform Catalog, Brand Admin có thể pull

```
[Super Admin — Quản lý Phim]
    │
    ▼
[Bấm "Thêm phim mới" — UC-031]
    │
    ▼
[Nhập metadata]
  ├── Tên phim, thể loại, thời lượng, ngôn ngữ, giới hạn tuổi, mô tả
  └── Media: poster URL, trailer URL
    │
    ▼
[Lưu]
[⚙️ Phim → PUBLISHED]
    │
    ▼
[Phim xuất hiện trong Platform Catalog]
Brand Admin thấy và có thể pull về (UC-021)
```

---

## Flow D2: Duyệt Brand + KYB

**Actor:** Super Admin (P-05)
**UC liên quan:** UC-035, UC-032
**Entry point:** Queue duyệt Brand / KYB
**Exit point:** Brand hoặc Cinema được ACTIVE hoặc REJECTED

> Chi tiết luồng duyệt được mô tả tại **Flow C1** (duyệt Brand) và **Flow C2** (duyệt KYB).

```
[Super Admin Dashboard]
    │
    ├── Queue "Duyệt Brand" (UC-035) → [Xem Flow C1 — phần Super Admin]
    └── Queue "Duyệt KYB"   (UC-032) → [Xem Flow C2 — phần Super Admin]
```

---

## Flow D3: Quản lý Người dùng & Audit Log

**Actor:** Super Admin (P-05)
**UC liên quan:** UC-033, UC-034
**Entry point:** Quản lý Người dùng / Audit Log
**Exit point:** Tài khoản cập nhật / Lịch sử thay đổi được tra cứu

```
─── Quản lý người dùng — UC-033 ───

[Quản lý Người dùng]
    │
    ▼
[Tìm kiếm user theo email / số điện thoại]
    │
    ▼
[Xem thông tin + lịch sử hoạt động]
    │
    ◆ Hành động
    ├── Khóa tài khoản → is_active: false
    ├── Mở khóa tài khoản → is_active: true
    └── Reset mật khẩu → Gửi email link reset


─── Xem Audit Log — UC-034 ───

[Audit Log]
    │
    ▼
[Filter]
  ├── Entity type: Cinema / Brand / User / Booking
  ├── Actor: user cụ thể
  └── Khoảng thời gian
    │
    ▼
[Danh sách thay đổi trạng thái]
Mỗi entry: Ai thay đổi? Thực thể nào? Từ trạng thái nào sang trạng thái nào? Khi nào?
```

---

## Bảng Tóm tắt Entry / Exit Points

| Flow | Actor | Trigger | Kết quả cuối |
|---|---|---|---|
| A1 | Guest | Tìm phim, chọn ghế | Vé QR gửi email + Guest Access Token 15p |
| A2 | Member | Tìm phim + dùng voucher | Vé QR + điểm loyalty được cộng |
| A3 | Guest | Redirect sau thanh toán | Xem vé ngay bằng token |
| A4 | Guest | Vào Lịch sử vé (OTP) | Danh sách vé + có thể gửi lại |
| A5 | Member | Vào Lịch sử vé (đăng nhập) | Danh sách vé + QR tái hiển thị |
| A6 | Member | Đủ điểm tích lũy | Voucher trong wallet |
| B1 | Brand Admin / Manager | Cinema mới được tạo | Phòng chiếu sẵn sàng lập lịch |
| B2 | Cinema Manager | Phim được phân bổ | Suất chiếu online cho khách đặt |
| B3 | Ticket Staff | Khách đến rạp | Vé vật lý in ra, khách vào phòng |
| B4 | Brand Admin / Manager | Cần khuyến mãi | Khuyến mãi ACTIVE tại rạp chỉ định |
| B5 | Manager / Brand Admin | Cần xem doanh thu | Báo cáo KPIs + xuất file |
| C1 | User → Super Admin | Muốn đăng ký Brand | Brand ACTIVE + tài khoản → BRAND_ADMIN |
| C2 | Brand Admin → Super Admin | Thêm rạp mới | Cinema ACTIVE sẵn sàng hoạt động |
| C3 | Admin → Brand → Cinema | Phim mới ra rạp | Suất chiếu hiển thị cho khách |
| C4 | Brand Admin | Quản lý nhân sự | Manager / Staff có tài khoản, đúng scope |
| C5 | Brand Admin | Thay đổi benchmark | is_primary hoán đổi + audit log |
| C6 | Brand Admin | Điều chỉnh chính sách | Tham số mới áp dụng từ ngày mai |
| D1 | Super Admin | Phim mới | Phim PUBLISHED trong Platform Catalog |
| D2 | Super Admin | Có hồ sơ PENDING | Brand / Cinema → ACTIVE hoặc REJECTED |
| D3 | Super Admin | Quản trị hệ thống | User cập nhật / Audit tra cứu được |
