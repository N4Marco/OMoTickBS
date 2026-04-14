# User Stories — OMoTickBS

> Format: **As a** [actor], **I want to** [action], **so that** [outcome].
> Mỗi story có Acceptance Criteria (AC) dạng checklist có thể kiểm tra được.
> Cross-reference: Mỗi story phải map đến ít nhất 1 Use Case trong `use-cases.md`.

---

## Epic 1: Ticket Booking (Đặt Vé)

### US-001: Tìm kiếm phim
**As a** khách hàng (Guest hoặc Member),  
**I want to** tìm kiếm phim theo tên, rạp, tỉnh thành và thể loại,  
**so that** tôi nhanh chóng tìm được phim và suất chiếu phù hợp với lịch của mình.

**UC:** UC-001, UC-002

**Acceptance Criteria:**
- [ ] Có thể tìm kiếm phim bằng ô search tự do (partial match theo tên phim)
- [ ] Có thể filter theo: tỉnh/thành phố, rạp, thể loại, ngày chiếu
- [ ] Kết quả hiển thị: poster, tên phim, thể loại, giới hạn độ tuổi, thời lượng
- [ ] Click vào phim → xem chi tiết + danh sách suất chiếu theo rạp + ngày
- [ ] Phim không có suất chiếu sắp tới hiển thị badge "Sắp chiếu"
- [ ] Kết quả trả về trong vòng 300ms (sử dụng cache Redis)

---

### US-002: Xem sơ đồ ghế real-time
**As a** khách hàng,  
**I want to** xem sơ đồ ghế của phòng chiếu với trạng thái cập nhật real-time,  
**so that** tôi chọn được ghế ưng ý mà không bị tranh chấp với người khác.

**UC:** UC-003

**Acceptance Criteria:**
- [ ] Sơ đồ ghế hiển thị đúng layout hàng-cột theo cấu hình phòng
- [ ] Ba trạng thái ghế phân biệt bằng màu sắc: trống (xanh) / đang giữ (vàng) / đã đặt (xám)
- [ ] Loại ghế hiển thị: Standard, VIP, Couple (theo cấu hình của cinema)
- [ ] Giá vé hiển thị khi hover vào ghế
- [ ] Ghế COUPLE phải chọn theo cặp, không thể chọn lẻ
- [ ] Tối đa 8 ghế / 1 lần đặt
- [ ] Tổng tiền tạm tính cập nhật ngay khi chọn/bỏ chọn ghế

---

### US-003: Đặt vé không cần tài khoản (Guest)
**As a** khách vãng lai,  
**I want to** mua vé xem phim mà không cần tạo tài khoản,  
**so that** tôi có thể mua vé nhanh chóng cho một lần đi xem phim.

**UC:** UC-003, UC-004, UC-006

**Acceptance Criteria:**
- [ ] Form yêu cầu tối thiểu: Họ tên, Email, Số điện thoại
- [ ] Validate: email định dạng hợp lệ; số điện thoại 9-11 chữ số VN
- [ ] Ghế được giữ trong 15 phút sau khi confirm → countdown timer hiển thị rõ
- [ ] Sau khi thanh toán thành công → vé QR Code gửi đến email trong vòng 30 giây
- [ ] Nếu thời gian giữ ghế hết → thông báo rõ ràng và quay về trang chọn ghế
- [ ] Không yêu cầu bất kỳ bước đăng nhập / đăng ký nào

---

### US-004: Đặt vé khi đăng nhập (Member)
**As a** thành viên đã đăng nhập,  
**I want to** thấy điểm thành viên và voucher của tôi trong quá trình đặt vé,  
**so that** tôi có thể áp dụng ưu đãi và tiết kiệm tiền.

**UC:** UC-005, UC-006, UC-044

**Acceptance Criteria:**
- [ ] Thông tin cá nhân (họ tên, email, SĐT) được điền sẵn từ profile
- [ ] Hiển thị số điểm thành viên hiện tại tại bước checkout
- [ ] Danh sách voucher còn hiệu lực được gợi ý tự động
- [ ] Tổng tiền cập nhật ngay khi chọn/bỏ voucher
- [ ] Chỉ có thể áp dụng 1 voucher tại 1 thời điểm
- [ ] Sau đặt vé thành công: điểm mới được cộng vào tài khoản (hiển thị ngay)

---

### US-005: Thanh toán qua cổng thanh toán
**As a** khách hàng,  
**I want to** thanh toán bằng VNPay, MoMo hoặc ZaloPay,  
**so that** tôi có thể dùng phương thức thanh toán quen thuộc của mình.

**UC:** UC-006

**Acceptance Criteria:**
- [ ] 3 cổng thanh toán hiển thị dạng radio button / card: VNPay, MoMo, ZaloPay
- [ ] Redirect đến trang gateway sau khi chọn (không mở tab mới)
- [ ] Sau khi quay lại từ gateway: hiển thị trạng thái giao dịch (thành công / thất bại)
- [ ] Trường hợp thất bại: thông báo rõ lý do, cho phép thử lại (trong thời gian còn hold) 
- [ ] Không cho phép double-submit (nút "Thanh toán" disabled sau click đầu tiên)

---

## Epic 2: User Account & Loyalty (Tài khoản & Tích điểm)

### US-011: Đăng ký tài khoản thành viên
**As a** khách vãng lai,  
**I want to** tạo tài khoản thành viên bằng email và mật khẩu,  
**so that** tôi có thể tích điểm và theo dõi lịch sử đặt vé.

**UC:** UC-041

**Acceptance Criteria:**
- [ ] Form đăng ký: Họ tên, Email, Mật khẩu (min 8 ký tự, ít nhất 1 chữ hoa + 1 số), Số điện thoại
- [ ] Email phải là duy nhất trong hệ thống
- [ ] Gửi email xác minh sau khi đăng ký; link xác minh hết hạn sau 24 giờ
- [ ] Tài khoản chỉ active sau khi xác minh email
- [ ] Hiển thị lỗi cụ thể khi: email đã tồn tại, mật khẩu yếu, SĐT không hợp lệ

---

### US-012: Đăng nhập và quản lý session
**As a** thành viên / nhân viên,  
**I want to** đăng nhập và giữ phiên đăng nhập,  
**so that** tôi không phải đăng nhập lại mỗi lần.

**UC:** UC-042

**Acceptance Criteria:**
- [ ] Đăng nhập bằng email + mật khẩu
- [ ] Access token hết hạn sau 15 phút; Refresh token hết hạn sau 7 ngày
- [ ] Tự động refresh access token (silent refresh) mà không làm gián đoạn UX
- [ ] Đăng xuất: invalidate token ngay lập tức (Redis blacklist)
- [ ] Sau 5 lần nhập sai mật khẩu: khóa tài khoản tạm thời 30 phút + thông báo
- [ ] Điều hướng đến đúng dashboard theo role sau khi đăng nhập (Member → trang chủ, Staff → dashboard)

---

### US-013: Xem và quản lý điểm thành viên
**As a** thành viên,  
**I want to** xem số điểm tích lũy và lịch sử giao dịch điểm,  
**so that** tôi biết mình đang có bao nhiêu điểm và khi nào được cộng/trừ.

**UC:** UC-043

**Acceptance Criteria:**
- [ ] Trang "Điểm & Voucher" hiển thị: tổng điểm hiện tại, điểm sắp hết hạn (nếu có)
- [ ] Lịch sử giao dịch điểm: cộng (booking), trừ (đổi voucher), với ngày tháng và lý do
- [ ] Công thức rõ ràng: "1 điểm / 10.000 VNĐ thanh toán"
- [ ] Nút "Đổi voucher" accessible ngay trên trang này

---

### US-014: Đổi điểm lấy voucher
**As a** thành viên,  
**I want to** đổi điểm lấy voucher giảm giá,  
**so that** tôi có thể tiết kiệm tiền cho lần mua vé tiếp theo.

**UC:** UC-043

**Acceptance Criteria:**
- [ ] Có thể đổi theo bội số 100 điểm (100pt = 10.000 VNĐ giảm giá)
- [ ] Feedback tức thì sau khi đổi: điểm trừ ngay, voucher xuất hiện trong wallet
- [ ] Voucher có hạn sử dụng 30 ngày kể từ ngày đổi
- [ ] Không thể đổi nếu điểm hiện tại < 100

---

### US-015: Xem lịch sử đặt vé
**As a** thành viên,  
**I want to** xem lại danh sách tất cả các vé đã mua,  
**so that** tôi có thể kiểm tra thông tin và tái hiển thị QR Code.

**UC:** UC-007, UC-008

**Acceptance Criteria:**
- [ ] Danh sách vé phân trang, sắp xếp theo ngày mới nhất
- [ ] Filter theo: trạng thái (Đã xem / Sắp chiếu / Hết hạn), rạp, tháng
- [ ] Từng vé hiển thị: tên phim, rạp, ngày giờ chiếu, số ghế, tổng tiền, trạng thái
- [ ] Click vào vé → xem chi tiết + hiển thị lại QR Code
- [ ] Nút "Gửi lại vé qua email" trên trang chi tiết

---

## Epic 3: Brand Onboarding & KYB

### US-021: Đăng ký Brand theo quy trình Self-Service (đa bước)
**As a** đối tác mới (P-06),  
**I want to** điền form đăng ký Brand theo từng bước, với hướng dẫn rõ ràng cho từng loại giấy tờ,  
**so that** tôi có thể tự hoàn thành hồ sơ mà không cần hỗ trợ trực tiếp.

**UC:** UC-020

**Acceptance Criteria:**
- [ ] Form chia 5 bước rõ ràng: (1) Thông tin Brand → (2) Giấy tờ Brand → (3) Thông tin Rạp chính → (4) Giấy tờ Rạp chính → (5) Xác nhận
- [ ] `onBlur` input tên brand: tự động kiểm tra trùng, hiển thị lỗi inline nếu đã tồn tại
- [ ] Bước 2 — 3 loại giấy tờ Brand (bắt buộc tất cả): `BUSINESS_REGISTRATION_CERTIFICATE`, `FILM_SCREENING_LICENSE`, `TRADEMARK_CERTIFICATE`; mỗi loại có tiêu đề, mô tả mục đích, hướng dẫn chụp, trường note tùy chọn
- [ ] Hỗ trợ định dạng: JPG, PNG, PDF; tối đa 10MB / file
- [ ] Bước 3 — nhập thông tin rạp chính; hệ thống tự gán `is_primary=true`
- [ ] Bước 4 — 5 loại giấy tờ Rạp; bắt buộc (3): `BRANCH_BUSINESS_CERTIFICATE`, `FIRE_SAFETY_CERTIFICATE`, `PREMISES_LEASE_CONTRACT`; tùy chọn cho phép null (2): `FOOD_SAFETY_LICENSE`, `CINEMA_LOCATION_LICENSE`; mỗi loại có trường note tùy chọn
- [ ] Bước 5 — tích chọn điều khoản trước khi submit
- [ ] Submit cuối cùng chuyển trạng thái `DRAFT → PENDING` bằng transaction nguyên tử

---

### US-022: Tiếp tục hồ sơ đăng ký còn dang dở (Draft Recovery)
**As a** đối tác mới (P-06),  
**I want to** quay lại và tiếp tục hồ sơ đã điền dở từ lần trước,  
**so that** tôi không phải bắt đầu lại từ đầu nếu bị gián đoạn.

**UC:** UC-020

**Acceptance Criteria:**
- [ ] Sau mỗi bước submit thành công, dữ liệu được lưu ngay vào DB với `status=DRAFT`
- [ ] Khi đăng nhập lại mà có DRAFT tồn tại: hiển thị prompt "Bạn có hồ sơ đang dở, tiếp tục?"
- [ ] Hệ thống tự nhảy đến bước đầu tiên chưa hoàn thành
- [ ] Cho phép quay về bước trước để chỉnh sửa thông tin đã điền
- [ ] Đối tác có thể hủy DRAFT và bắt đầu lại

---

    ### US-023: Theo dõi trạng thái hồ sơ Brand
**As a** đối tác mới (P-06),  
**I want to** biết hồ sơ của mình đang ở trạng thái nào,  
**so that** tôi không phải chờ đợi mà không biết gì.

**UC:** UC-020, UC-035

**Acceptance Criteria:**
- [ ] Trang trạng thái hiển thị: `DRAFT` / `PENDING` / `ACTIVE` với mô tả rõ nghĩa
- [ ] Nếu `PENDING`: hiển thị thời gian nộp, hướng dẫn chờ đợi
- [ ] Nếu bị từ chối: hiển thị lý do từ chối và hướng dẫn bổ sung hồ sơ
- [ ] Nhận email thông báo khi trạng thái thay đổi (PENDING → ACTIVE hoặc bị từ chối)
- [ ] Sau khi ACTIVE: được điều hướng tự động đến Brand Dashboard khi đăng nhập

---

### US-024: Duyệt đăng ký Brand (Super Admin)
**As a** Super Admin (P-05),  
**I want to** xem xét và phê duyệt hoặc từ chối hồ sơ đăng ký Brand,  
**so that** chỉ những thương hiệu hợp lệ về pháp lý mới được phép hoạt động trên nền tảng.

**UC:** UC-035

**Acceptance Criteria:**
- [ ] Queue danh sách Brand `PENDING`, sắp xếp theo thời gian nộp (FIFO)
- [ ] Xem chi tiết hồ sơ: thông tin brand, tất cả giấy tờ pháp lý (có note của đối tác), thông tin rạp chính
- [ ] Preview giấy tờ trực tiếp trong dashboard (Cloudinary viewer, không cần download)
- [ ] Hệ thống chỉ hiển thị các bước đối tác đã hoàn thành
- [ ] Duyệt: Brand → `ACTIVE`; `owner_id` được gán thêm scope `BRAND_ADMIN`; email thông báo tự động gửi
- [ ] Từ chối: bắt buộc nhập lý do; Brand giữ `PENDING`; email phản hồi gửi đến tài khoản owner
- [ ] Ghi audit log với actor, thời gian, trạng thái trước/sau

---

## Epic 4: Movie Distribution Pipeline

### US-031: Push phim lên nền tảng (Super Admin)
**As a** Super Admin,  
**I want to** thêm phim mới vào catalog nền tảng,  
**so that** các Brand Admin có thể pull phim về cho hệ thống rạp của mình.

**UC:** UC-031

**Acceptance Criteria:**
- [ ] Form thêm phim: Tên (VI/EN), Thể loại (multi-select), Thời lượng, Giới hạn tuổi, Ngôn ngữ, Mô tả, Poster URL, Trailer URL
- [ ] Validate: thời lượng > 0; giới hạn tuổi là enum hợp lệ (G, PG, PG-13, R, NC-17)
- [ ] Sau khi tạo: phim ngay lập tức xuất hiện trong catalog cho Brand Admin
- [ ] Có thể cập nhật / xóa phim (xóa mềm, không ảnh hưởng screening đã lên lịch)

---

### US-032: Pull phim về danh mục chuỗi (Brand Admin)
**As a** Brand Admin,  
**I want to** chọn lọc và pull phim từ catalog nền tảng về danh mục chuỗi rạp của mình,  
**so that** các rạp thuộc chuỗi có thể lập lịch chiếu phim đó.

**UC:** UC-021, UC-022

**Acceptance Criteria:**
- [ ] Catalog nền tảng hiển thị tất cả phim đang `PUBLISHED`
- [ ] Filter theo: thể loại, giới hạn tuổi, chưa pull / đã pull
- [ ] Pull phim = 1 click; Confirm nếu cần
- [ ] Phim đã pull xuất hiện trong tab "Danh mục của tôi"
- [ ] Có thể "unpull" phim nếu chưa có screening nào dùng phim đó

---

### US-033: Phân bổ phim cho cinema và lập lịch chiếu
**As a** Brand Admin / Cinema Manager,  
**I want to** phân bổ phim cho rạp cụ thể và lập lịch chiếu chi tiết,  
**so that** khán giả có thể đặt vé cho suất chiếu đó.

**UC:** UC-022, UC-013

**Acceptance Criteria:**
- [ ] Brand Admin phân bổ phim cho ≥1 cinema; Cinema Manager chỉ thấy phim đã được phân bổ
- [ ] Lập lịch chiếu: chọn phim, phòng, ngày, giờ; hệ thống tự tính giờ kết thúc
- [ ] Cảnh báo trùng lịch phòng chiếu trước khi lưu
- [ ] Suất chiếu mới từ ngày hôm sau trở đi mới được hiển thị ra ngoài (tránh đặt vé cho suất đã qua)

---

## Epic 5: Cinema Operations (Vận hành Rạp)

### US-041: Cấu hình phòng chiếu và sơ đồ ghế
**As a** Cinema Manager,  
**I want to** cấu hình phòng chiếu với sơ đồ ghế tùy chỉnh,  
**so that** hệ thống phản ánh đúng thực tế bố trí ghế ngồi của rạp.

**UC:** UC-011, UC-012

**Acceptance Criteria:**
- [ ] Tạo phòng với số hàng và cột tùy chỉnh
- [ ] Có thể đánh dấu ô là "không có ghế" (lối đi, màn hình chiếu)
- [ ] Gắn seat type (loại ghế) cho từng ghế hoặc cho cả hàng
- [ ] Preview sơ đồ ghế trước khi lưu
- [ ] Không thể thay đổi sơ đồ ghế khi phòng đang có suất chiếu trong tương lai

---

### US-042: Tạo sự kiện và khuyến mãi
**As a** Cinema Manager,  
**I want to** tạo sự kiện giảm giá theo ngày hoặc giờ chiếu,  
**so that** rạp có thể thu hút khách hàng vào các khung giờ thấp điểm.

**UC:** UC-014

**Acceptance Criteria:**
- [ ] Tạo event với: Tên, Mô tả, Thời gian hiệu lực (từ ngày - đến ngày), Loại giảm giá (% hoặc VNĐ cố định), Điều kiện áp dụng (tất cả / loại ghế cụ thể / giờ chiếu cụ thể)
- [ ] Nhiều event có thể chồng lên nhau; hệ thống áp dụng discount lớn nhất
- [ ] Event được hiển thị badge trên trang chọn suất chiếu (phía customer)
- [ ] Không thể tạo event với ngày kết thúc trước ngày bắt đầu
