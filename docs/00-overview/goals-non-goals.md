# Goals & Non-Goals — OMoTickBS V1

> Tài liệu này xác định **ranh giới phạm vi** của phiên bản V1 (MVP). Bất kỳ tính năng nào không được liệt kê trong phần Goals đều **nằm ngoài phạm vi** của V1, bất kể yêu cầu phát sinh trong quá trình phát triển.

---

## 1. Goals — Mục tiêu V1 phải đạt được

### G-01: Cinema Onboarding & KYB

- **G-01.1** Cho phép đại diện Brand đăng ký chuỗi rạp (Brand), rạp chính đầu tiên (Cinema), tài khoản Brand Admin và Cinema Manager trong một luồng duy nhất.
- **G-01.2** Hỗ trợ nộp hồ sơ pháp lý (Giấy phép kinh doanh, Hợp đồng thuê mặt bằng, CCCD đại diện) với đính kèm file ảnh/PDF lưu trữ trên Cloudinary.
- **G-01.3** Super Admin có thể duyệt (Approve) hoặc từ chối (Reject) hồ sơ KYB với lý do cụ thể. Mọi thay đổi trạng thái được ghi Audit Log.
- **G-01.4** Brand Admin có thể mở thêm rạp chi nhánh và nộp hồ sơ KYB riêng cho từng rạp. Super Admin duyệt từng rạp riêng lẻ.
- **G-01.5** Cinema chỉ được phép bán vé khi ở trạng thái `ACTIVE` (sau khi KYB được duyệt).

### G-02: Movie Distribution Pipeline

- **G-02.1** Super Admin có toàn quyền tạo, cập nhật và xóa thông tin phim trên nền tảng (tên, thể loại, mô tả, poster, trailer URL, thời lượng, ngôn ngữ, giới hạn tuổi).
- **G-02.2** Brand Admin có thể duyệt danh mục phim của nền tảng và **pull (kéo)** về danh mục của chuỗi (phim không bị pull sẽ không hiển thị ở các rạp thuộc chuỗi đó).
- **G-02.3** Brand Admin có thể phân bổ phim đã pull cho một hoặc nhiều cinema thuộc chuỗi.
- **G-02.4** Cinema Manager có thể tạo lịch chiếu (Screening) cho phim đã được Brand Admin phân bổ, chỉ định phòng chiếu (Room) và thời gian chiếu cụ thể.

### G-03: Room & Seat Configuration

- **G-03.1** Cinema Manager có thể tạo và cấu hình nhiều phòng chiếu (Room) cho một cinema.
- **G-03.2** Hỗ trợ mô hình ghế linh hoạt: Cinema tự định nghĩa loại ghế (ví dụ: Standard, VIP, Couple, IMAX) và giá tương ứng.
- **G-03.3** Mỗi phòng chiếu có sơ đồ ghế (seat map) dạng hàng-cột. Mỗi ghế được gắn với một loại ghế (seat type).
- **G-03.4** Giá vé cuối cùng = giá cơ bản của loại ghế trong buổi chiếu + hệ số điều chỉnh theo event/voucher.

### G-04: Ticket Booking — Guest

- **G-04.1** Khách vãng lai có thể tìm kiếm phim theo tên, rạp, tỉnh thành, thể loại và ngày chiếu mà không cần đăng nhập.
- **G-04.2** Khách vãng lai có thể xem sơ đồ ghế real-time (trạng thái: trống / đang giữ / đã đặt).
- **G-04.3** Khách vãng lai có thể chọn tối đa 8 ghế trong một lần đặt.
- **G-04.4** Hệ thống giữ ghế (seat hold) trong **15 phút** kể từ khi khách chọn ghế. Sau 15 phút không thanh toán, ghế tự động được giải phóng.
- **G-04.5** Khách vãng lai phải cung cấp **email** và **số điện thoại** hợp lệ để hoàn tất đặt vé.
- **G-04.6** Vé được gửi đến email khách hàng dưới dạng QR Code (Resend) sau khi thanh toán thành công.

### G-05: Ticket Booking — Member

- **G-05.1** Tất cả tính năng của Guest Booking đều áp dụng cho Member.
- **G-05.2** Member có thể áp dụng voucher giảm giá khi đặt vé.
- **G-05.3** Member tự động tích điểm sau mỗi giao dịch thành công (1 điểm / 10.000 VNĐ).
- **G-05.4** Member có thể xem toàn bộ lịch sử đặt vé.
- **G-05.5** Member có thể đổi điểm lấy voucher (100 điểm = voucher 10.000 VNĐ).

### G-06: Payment

- **G-06.1** Hỗ trợ thanh toán qua **VNPay** (V1 core gateway).
- **G-06.2** Hỗ trợ thanh toán qua **MoMo** và **ZaloPay** (cùng V1, song song với VNPay).
- **G-06.3** Toàn bộ luồng thanh toán phải xử lý webhook từ cổng thanh toán một cách idempotent (tránh ghi nhận trùng lặp).
- **G-06.4** Nếu payment timeout (15 phút) hoặc thất bại, ghế được giải phóng tự động.

### G-07: Authentication & RBAC

- **G-07.1** Xác thực bằng JWT stateless + Redis token blacklist (logout).
- **G-07.2** Thực thi phân quyền theo mô hình RBAC có phạm vi (scoped): `SUPER_ADMIN` (global), `BRAND_ADMIN` (brand scope), `CINEMA_MANAGER` (cinema scope).
- **G-07.3** Đăng ký tài khoản Member bằng email + mật khẩu. Hỗ trợ quên mật khẩu qua email.

### G-08: Notifications

- **G-08.1** Gửi email xác nhận vé (có QR Code) qua **Resend** sau thanh toán thành công.
- **G-08.2** Gửi email thông báo kết quả duyệt KYB (approved / rejected) đến Brand Admin.
- **G-08.3** Push notification qua **Firebase** cho member khi có sự kiện mới từ rạp đã theo dõi *(nice-to-have V1, không block release)*.

---

## 2. Non-Goals — Ngoài phạm vi V1

> Các hạng mục này **không được triển khai** trong V1. Yêu cầu implement bất kỳ mục nào dưới đây phải trải qua quy trình Change Request chính thức.

| ID | Non-Goal | Ghi chú / Dự kiến phiên bản |
|---|---|---|
| NG-01 | Mobile native app (iOS / Android) | V3 — React Native hoặc Flutter |
| NG-02 | Food & beverage ordering tại rạp | Không có trong roadmap |
| NG-03 | Livestream / virtual cinema online | Không có trong roadmap |
| NG-04 | Đa ngôn ngữ (multi-language UI) | V2 — English support |
| NG-05 | Gợi ý ghế / phim bằng AI | V3 |
| NG-06 | Tích hợp POS / máy bán vé tại quầy | Ngoài phạm vi nền tảng |
| NG-07 | Chương trình loyalty phân hạng (Bronze/Silver/Gold tiers) | V2 |
| NG-08 | Hủy vé / hoàn tiền sau khi đặt thành công | V2 — cần thỏa thuận với payment gateways |
| NG-09 | Analytics dashboard bên thứ ba (Google Analytics, Mixpanel...) | V3 — chỉ có internal audit log ở V1 |
| NG-10 | Multi-tenant white-label (mỗi brand có domain riêng) | Ngoài phạm vi |
| NG-11 | API public cho bên thứ ba tích hợp | V2 — cần API key management |
| NG-12 | Thanh toán quốc tế / ngoại tệ | V3 |
| NG-13 | Tích hợp hệ thống CRM ngoài | Ngoài phạm vi |
| NG-14 | Offline mode (Progressive Web App) | Không dự kiến |
| NG-15 | Cinema events phức tạp (gala, Q&A, fan meeting) | V2 — V1 chỉ có discount event đơn giản |

---

## 3. Các quyết định đã được chốt (Frozen Decisions)

Những quyết định dưới đây **không được thay đổi** trong V1 mà không có sự đồng thuận từ toàn bộ team:

| Quyết định | Giá trị chốt | Lý do |
|---|---|---|
| Payment gateways | VNPay, MoMo, ZaloPay | Phủ 90%+ thị trường VN |
| Seat model | Cinema-defined (linh hoạt) | Phù hợp đa dạng loại rạp |
| Loyalty rate | 1pt / 10.000 VNĐ; 100pt = voucher 10.000 VNĐ | Đơn giản, dễ giải thích |
| Seat hold TTL | 15 phút | Cân bằng UX và tránh ghế bị hold lâu |
| Auth model | JWT stateless + Redis blacklist | Stateless cho scale, blacklist cho logout |
| V1 cancellation | Không hỗ trợ hủy vé | Đơn giản hóa V1, tránh hoàn tiền phức tạp |
| Media storage | Cloudinary | SDK tốt, free tier phù hợp dev |
| Email service | Resend | Developer-friendly, reliability cao |

---

## 4. Tiêu chí thành công V1 (Success Criteria)

- [ ] Ít nhất 1 brand / 2 cinema hoàn thành luồng KYB từ đầu đến cuối trong môi trường staging.
- [ ] Booking flow (Guest + Member) hoàn thành end-to-end với VNPay sandbox.
- [ ] Vé QR Code được gửi thành công đến email của khách hàng dưới 30 giây sau khi thanh toán.
- [ ] Seat hold timeout hoạt động chính xác: ghế được giải phóng sau 15 phút không thanh toán.
- [ ] Tất cả API của RBAC: các role không được phép nhận HTTP 403, không nhận HTTP 200.
- [ ] Unit test coverage ≥ 80% trên tầng Service (backend).
- [ ] Không có lỗ hổng OWASP Top 10 trong security scan trước khi release.
