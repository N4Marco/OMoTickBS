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
- [ ] Ghế được giữ theo TTL cấu hình Brand (mặc định 15 phút) → countdown timer hiển thị rõ
- [ ] Khi bấm "Đặt ghế": hệ thống validate ngay quy tắc ghế (BLOCK_SINGLE_SEAT_IN_MIDDLE, BLOCK_SINGLE_SEAT_AT_EDGE); báo lỗi inline và highlight ghế vi phạm màu cam nếu không hợp lệ
- [ ] Sau khi thanh toán thành công → vé QR Code gửi đến email trong vòng 30 giây; redirect đến `/booking/success?accessToken=...` (JWT ngắn hạn 15 phút)
- [ ] Webhook từ gateway là nguồn xác nhận duy nhất: dù Redis TTL đã hết, nếu webhook hợp lệ → Booking vẫn CONFIRMED
- [ ] Nếu thời gian giữ ghế hết trước khi redirect đến gateway → thông báo rõ ràng và quay về trang chọn ghế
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
- [ ] Backend xác minh chữ ký webhook trước khi cập nhật trạng thái booking
- [ ] Webhook là nguồn sự thật duy nhất: nếu webhook thành công đến sau khi Redis TTL hết, hệ thống vẫn CONFIRMED booking và tái tạo trạng thái ghế BOOKED; ghi alert vào audit log để kế toán đối soát
- [ ] Trường hợp thất bại: hiển thị modal kèm lý do (không chuyển trang), nút "Thử lại" quay về chọn phương thức thanh toán
- [ ] Booking EXPIRED (timeout 15 phút không có webhook) → job tự động release seat hold
- [ ] Không cho phép double-submit (nút "Thanh toán" disabled sau click đầu tiên)

---

### US-006: Guest xem lịch sử vé qua OTP
**As a** khách vãng lai,  
**I want to** tra cứu vé đã đặt bằng email và OTP mà không cần tài khoản,  
**so that** tôi có thể xem lại vé khi Guest Access Token đã hết hạn.

**UC:** UC-007 (guest)

**Acceptance Criteria:**
- [ ] Trang "Lịch sử vé" hiển thị form gồm 2 input: Email và Mã OTP
- [ ] Nút "Gửi OTP" gửi mã đến email đã nhập; countdown 60 giây trước khi cho phép gửi lại
- [ ] Nhập OTP đúng → hiển thị danh sách vé liên kết với email đó bên dưới form
- [ ] Nhập OTP sai → hiển thị lỗi inline, cho phép thử lại
- [ ] Mỗi item trong danh sách hiển thị: tên phim, rạp, giờ chiếu, trạng thái, nút "Gửi lại"
- [ ] OTP hết hạn sau 5 phút

---

### US-007: Gửi lại vé qua email
**As a** khách hàng (Guest hoặc Member),  
**I want to** gửi lại vé và QR Code về email của mình,  
**so that** tôi có thể vào rạp khi bị mất vé gốc.

**UC:** UC-008

**Acceptance Criteria:**
- [ ] Nút "Gửi lại vé" xuất hiện tại màn hình lịch sử vé (cả Guest và Member)
- [ ] Hệ thống validate: nếu suất chiếu đã kết thúc → từ chối với thông báo "Không thể gửi lại vé đã chiếu"
- [ ] Nếu suất chiếu chưa đến hoặc đang trong giờ chiếu → gửi email thành công trong vòng 30 giây
- [ ] Booking phải ở trạng thái `CONFIRMED` mới được gửi lại
- [ ] Thông báo xác nhận "Đã gửi lại vé đến [email]" sau khi gửi thành công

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

### US-021: Đăng ký Brand bằng một form duy nhất
**As a** user đã đăng nhập,  
**I want to** điền một form đăng ký Brand tập trung tại một điểm vào rõ ràng trong hệ thống,  
**so that** tôi có thể gửi hồ sơ nhanh mà không phải đi qua onboarding nhiều bước.

**UC:** UC-020

**Acceptance Criteria:**
- [ ] Có 1 entry point rõ ràng sau đăng nhập, ưu tiên đặt tại dashboard với CTA `Đăng ký Brand`
- [ ] Form chỉ gồm 3 phần: `Thông tin Brand`, `Tài liệu minh chứng`, `Điều khoản và xác nhận`
- [ ] `Thông tin Brand` chứa các trường tối thiểu để admin nhận diện và liên hệ brand
- [ ] `Tài liệu minh chứng` cho phép đính kèm nhiều file và hiển thị lỗi nếu thiếu tài liệu bắt buộc
- [ ] `Điều khoản và xác nhận` bắt buộc phải tick trước khi nút `Submit` được kích hoạt
- [ ] Sau khi submit thành công, hệ thống tạo hồ sơ Brand ở trạng thái `PENDING`

---

### US-022: Theo dõi trạng thái hồ sơ đăng ký Brand
**As a** user đã nộp hồ sơ Brand,  
**I want to** xem được hồ sơ của mình đang chờ duyệt, được duyệt hay bị từ chối,  
**so that** tôi biết bước tiếp theo cần làm gì.

**UC:** UC-020

**Acceptance Criteria:**
- [ ] Có màn hình trạng thái hồ sơ sau khi user submit thành công
- [ ] Trạng thái tối thiểu gồm: `PENDING`, `ACTIVE`, `REJECTED`
- [ ] Nếu `PENDING`, hệ thống thông báo rõ hồ sơ đang chờ admin review
- [ ] Nếu `REJECTED`, hiển thị lý do để user chuẩn bị gửi lại
- [ ] Nếu `ACTIVE`, user được hướng dẫn truy cập khu vực Brand Admin

---

### US-023: Tài khoản được nâng quyền sau khi Brand được duyệt
**As a** user đã nộp hồ sơ Brand,  
**I want to** dùng lại chính tài khoản cũ sau khi hồ sơ được approve,  
**so that** tôi không phải tạo tài khoản mới để vận hành brand.

**UC:** UC-020, UC-035

**Acceptance Criteria:**
- [ ] Khi admin approve, hệ thống gán thêm role `BRAND_ADMIN` cho user đã nộp hồ sơ
- [ ] User không cần đăng ký lại hay tạo tài khoản nội bộ mới
- [ ] Sau lần đăng nhập tiếp theo, user truy cập được dashboard của Brand
- [ ] Quyền tối thiểu của Brand Admin trong MVP gồm: quản lý tài khoản rạp, xem doanh thu tổng, pull phim từ bảng phim, xem chi tiết cụm rạp

---

### US-024: Duyệt đăng ký Brand (Super Admin)
**As a** Super Admin (P-05),  
**I want to** xem xét và phê duyệt hoặc từ chối hồ sơ đăng ký Brand,  
**so that** chỉ những thương hiệu hợp lệ về pháp lý mới được phép hoạt động trên nền tảng.

**UC:** UC-035

**Acceptance Criteria:**
- [ ] Queue danh sách Brand `PENDING`, sắp xếp theo thời gian nộp (FIFO)
- [ ] Xem chi tiết hồ sơ: thông tin brand, tài liệu minh chứng, xác nhận điều khoản
- [ ] Preview tài liệu trực tiếp trong dashboard nếu file hỗ trợ
- [ ] Duyệt: Brand → `ACTIVE`; `owner_id` được gán thêm scope `BRAND_ADMIN`; email thông báo tự động gửi
- [ ] Từ chối: bắt buộc nhập lý do; hồ sơ chuyển `REJECTED`; email phản hồi gửi đến tài khoản owner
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

### US-042: Tạo sự kiện và khuyến mãi (Cinema Manager)
**As a** Cinema Manager,  
**I want to** đề xuất sự kiện giảm giá tại rạp,  
**so that** rạp có thể thu hút khách hàng vào các khung giờ thấp điểm.

**UC:** UC-014

**Acceptance Criteria:**
- [ ] Nút "Tạo khuyến mãi" chỉ hiển thị nếu Brand Admin bật `allow_cinema_promotion` (UC-028)
- [ ] Tạo đề xuất với: Tên, Mô tả, Thời gian hiệu lực, Loại giảm giá (% hoặc VNĐ cố định), Điều kiện áp dụng, Lý do đề xuất
- [ ] Sau khi submit: trạng thái `PENDING`; Cinema Manager thấy lý do trong log nếu bị từ chối
- [ ] Nếu `AUTO_APPROVE_PROMOTION = true` (UC-028): khuyến mãi kích hoạt ngay không cần duyệt
- [ ] Event được hiển thị badge trên trang chọn suất chiếu (phía customer) sau khi APPROVED
- [ ] Không thể tạo event với ngày kết thúc trước ngày bắt đầu

---

### US-043: Xem báo cáo doanh thu suất chiếu
**As a** Cinema Manager,  
**I want to** xem báo cáo doanh thu và tỷ lệ lấp đầy của rạp mình,  
**so that** tôi có thể điều chỉnh lịch chiếu và cải thiện hiệu suất.

**UC:** UC-015

**Acceptance Criteria:**
- [ ] Dashboard hiển thị Counter Cards: Tổng doanh thu, Tổng vé, Tỷ lệ lấp đầy trung bình, Phim ăn khách nhất
- [ ] Bảng chi tiết suất chiếu: tên phim, giờ, phòng, lấp đầy (%), doanh thu
- [ ] Breakdown theo phim (vs. chỉ tiêu UC-022), theo loại phòng, theo loại ghế
- [ ] Breakdown theo phương thức thanh toán (VNPay / MoMo / ZaloPay) để đối soát kế toán
- [ ] Cinema Manager chỉ thấy dữ liệu của rạp được gán scope
- [ ] Xuất báo cáo ra Excel / PDF
- [ ] Bộ lọc: khoảng thời gian, phim, phòng chiếu

---

### US-044: Check-in và in vé tại rạp
**As a** nhân viên bán vé (P-07),  
**I want to** quét QR Code hoặc nhập Booking ID để xác nhận vé và in vé vật lý,  
**so that** khách hàng có thể vào phòng chiếu.

**UC:** UC-016

**Acceptance Criteria:**
- [ ] Có thể quét QR Code bằng camera hoặc nhập Booking ID thủ công
- [ ] Kết quả tra cứu hiển thị: tên phim, phòng, ghế, giờ chiếu, tổng tiền
- [ ] Hệ thống từ chối check-in nếu: trạng thái không phải `CONFIRMED`, vé thuộc rạp khác
- [ ] Vé đã `CHECKED_IN`: báo đỏ kèm "Đã sử dụng lúc [giờ] bởi NV [tên]" — ngăn gian lận
- [ ] Sau check-in thành công: ghi nhận `staff_id` + `timestamp`; Booking → `CHECKED_IN`
- [ ] Lệnh in gửi đến máy in nhiệt; nếu lỗi (hết giấy, kẹt giấy) → hiển thị cảnh báo + nút "In lại"
- [ ] Nút "In lại" chỉ gửi lại lệnh in, không thay đổi trạng thái `CHECKED_IN`; có thể bấm nhiều lần

---

### US-045: Khai báo hạ tầng rạp (Onboarding Infrastructure)
**As a** Brand Admin hoặc Cinema Manager (nếu được gán quyền),  
**I want to** cấu hình loại phòng, loại ghế và bảng giá cơ sở cho cinema,  
**so that** Cinema Manager có thể tạo phòng chiếu và lập lịch chiếu.

**UC:** UC-026

**Acceptance Criteria:**
- [ ] Có thể thực hiện ở bất kỳ trạng thái Cinema nào: DRAFT, PENDING, INFRA_READY, ACTIVE
- [ ] Bước 1: Định nghĩa danh mục Loại phòng (chọn từ template Brand hoặc tạo mới)
- [ ] Bước 2: Định nghĩa danh mục Loại ghế (Standard, VIP, Sweetbox, Bed, ...)
- [ ] Bước 3: Thiết lập bảng giá cơ sở theo Loại ghế × Loại phòng (mỗi chi nhánh được đặt riêng)
- [ ] Cinema Manager chỉ có quyền truy cập nếu Brand Admin gán quyền cấu hình
- [ ] Dữ liệu hạ tầng là điều kiện tiên quyết trước khi tạo phòng chiếu cụ thể (US-041)

---

## Epic 6: Brand Chain Management (Quản lý Chuỗi Rạp)

### US-051: Nộp hồ sơ KYB cho rạp mới
**As a** Brand Admin,  
**I want to** nộp hồ sơ pháp lý trực tuyến để mở chi nhánh rạp mới,  
**so that** rạp được duyệt và đi vào hoạt động mà không cần gặp trực tiếp.

**UC:** UC-023, UC-032

**Acceptance Criteria:**
- [ ] Form nhập: tên rạp, địa chỉ đầy đủ, tỉnh/thành, tọa độ GPS, hotline
- [ ] Upload tài liệu pháp lý lên Cloudinary; hỗ trợ nhiều file; hiển thị danh sách đã upload và định dạng được chấp nhận
- [ ] Sau khi gửi: Cinema ở trạng thái `PENDING`; rạp đầu tiên của Brand tự động gán `is_primary = true`
- [ ] Trang xác nhận gợi ý "Cấu hình hạ tầng ngay" → UC-026
- [ ] Brand Admin thấy trạng thái hồ sơ KYB (PENDING / CONDITIONALLY_APPROVED / VERIFIED / REJECTED) và lý do từ chối nếu có
- [ ] Khi bị từ chối, Brand Admin có thể nộp lại (tạo version mới KYB)

---

### US-052: Xem dashboard tổng Brand
**As a** Brand Admin,  
**I want to** theo dõi sức khỏe tài chính và hiệu suất của toàn bộ chuỗi rạp,  
**so that** tôi có thể ra quyết định điều phối phim, giá và marketing nhanh chóng.

**UC:** UC-025

**Acceptance Criteria:**
- [ ] Bộ lọc cấp cao: khoảng thời gian, nhóm rạp theo tỉnh/thành, rạp cụ thể
- [ ] Tầng 1 — Financial Health: Doanh thu thực tế vs. mục tiêu, cơ cấu theo loại phòng/ghế
- [ ] Tầng 2 — Movie Portfolio: Market share từng phim, Revenue per Show
- [ ] Tầng 3 — Cinema Ranking: xếp hạng rạp, bản đồ nhiệt theo tỉnh/thành
- [ ] Tầng 4 — Compliance: Danh sách rạp vi phạm chỉ tiêu lập lịch (UC-022); cảnh báo màu đỏ
- [ ] Click vào rạp hoặc phim → drill-down đến báo cáo chi tiết (US-043)

---

### US-053: Quản lý tài khoản Cinema Manager
**As a** Brand Admin,  
**I want to** tạo, cập nhật và khóa tài khoản Cinema Manager,  
**so that** chỉ những người có thẩm quyền mới truy cập được hệ thống vận hành rạp.

**UC:** UC-024

**Acceptance Criteria:**
- [ ] Tạo Manager: nhập Họ tên, Email, Số điện thoại; chọn rạp được gán scope
- [ ] Hệ thống tự gửi email kích hoạt / mật khẩu tạm thời
- [ ] Ghi log tạo tài khoản kèm brand_id, cinema_id, actor thực hiện
- [ ] Khóa tài khoản: `is_active = false`; revoke tất cả JWT session hiện tại ngay lập tức
- [ ] Brand Admin có thể gửi link reset mật khẩu cho Manager
- [ ] Manager chỉ thấy và thao tác trên dữ liệu của rạp được gán scope

---

### US-054: Quản lý tài khoản Ticket Staff
**As a** Brand Admin hoặc Cinema Manager (nếu được phép),  
**I want to** tạo và quản lý tài khoản nhân viên bán vé,  
**so that** nhân viên tại quầy có thể đăng nhập và thực hiện check-in.

**UC:** UC-029

**Acceptance Criteria:**
- [ ] Nút "Thêm nhân viên" chỉ hiển thị nếu actor có quyền theo brand config (UC-028)
- [ ] Nhập: Họ tên, Username/Email, Mã nhân viên
- [ ] Hệ thống tự gán role `TICKET_STAFF` và scope vào rạp hiện hành; status ban đầu `ACTIVE`
- [ ] Cinema Manager bị báo lỗi phân quyền nếu Brand Admin tắt quyền tạo Staff
- [ ] Có thể khóa / mở khóa tài khoản Staff; revoke JWT session khi khóa

---

### US-055: Thay đổi Rạp chính
**As a** Brand Admin,  
**I want to** chỉ định rạp khác làm rạp chính (primary) của chuỗi,  
**so that** các template giá và báo cáo benchmark lấy từ đúng rạp làm chuẩn.

**UC:** UC-027

**Acceptance Criteria:**
- [ ] Danh sách rạp hiển thị nhãn "Primary" tại rạp hiện tại
- [ ] Chọn rạp mới → hiển thị dialog cảnh báo trước khi xác nhận
- [ ] Thực hiện bằng transaction: rạp cũ `is_primary = false`, rạp mới `is_primary = true`
- [ ] Ghi Audit Log: ai thay đổi, thời điểm, từ rạp nào sang rạp nào
- [ ] Nếu cấu hình hạ tầng (loại phòng, bảng giá) của 2 rạp khác nhau → hiển thị banner cảnh báo kèm nút dẫn đến UC-026 để cập nhật

---

### US-056: Cấu hình chính sách vận hành Brand
**As a** Brand Admin,  
**I want to** tùy chỉnh các tham số vận hành áp dụng cho toàn chuỗi,  
**so that** hệ thống hoạt động đúng theo quy trình kinh doanh của Brand.

**UC:** UC-028

**Acceptance Criteria:**
- [ ] Panel cấu hình mở được từ bất kỳ màn hình quản trị nào (Global Settings Drawer)
- [ ] Các tham số có thể chỉnh: `SEAT_HOLD_TTL`, `MAX_SEATS_PER_ORDER`, `BLOCK_SINGLE_SEAT_AT_EDGE`, `BLOCK_SINGLE_SEAT_IN_MIDDLE`, `IGNORE_BLOCK_WHEN_OCCUPANCY_LESS_THAN`, `IGNORE_RULE_BEFORE_SHOWTIME`, `SEAT_TYPE_ROW_EXEMPT`, `CLEANING_BUFFER_TIME`, `AUTO_APPROVE_PROMOTION`
- [ ] Hiển thị giá trị mặc định hệ thống bên cạnh giá trị hiện tại
- [ ] Thay đổi có hiệu lực từ ngày hôm sau; thông báo rõ ràng cho Brand Admin
- [ ] Nút "Reset to System Default" khôi phục tất cả về mặc định nền tảng
- [ ] Ghi Audit Log mỗi lần thay đổi config

---

### US-057: Phân bổ khuyến mãi toàn chuỗi
**As a** Brand Admin,  
**I want to** tạo và kiểm soát khuyến mãi áp dụng cho nhiều rạp trong chuỗi,  
**so that** chiến dịch marketing được thực thi đồng nhất và có kiểm soát.

**UC:** UC-014

**Acceptance Criteria:**
- [ ] Tạo khuyến mãi với: mức giảm, phim áp dụng, loại ghế, thời gian hiệu lực
- [ ] Chọn phạm vi: tất cả rạp hoặc tick từng rạp trong chuỗi
- [ ] Kích hoạt trực tiếp không cần duyệt (Brand Admin có full quyền)
- [ ] Ghi Audit Log: ai tạo, thời điểm, phạm vi áp dụng
- [ ] Xem, sửa, tắt khuyến mãi đang chạy
- [ ] Xem và Approve / Reject đề xuất khuyến mãi từ Cinema Manager (US-042)

---

## Epic 7: Platform Administration (Quản trị Nền tảng)

### US-061: Duyệt hồ sơ KYB Cinema
**As a** Super Admin,  
**I want to** xem xét và phê duyệt hồ sơ KYB của cinema mới,  
**so that** chỉ các rạp đủ điều kiện pháp lý mới được phép bán vé trên nền tảng.

**UC:** UC-032

**Acceptance Criteria:**
- [ ] Queue hiển thị hồ sơ KYB `PENDING`, sắp xếp theo thời gian nộp (FIFO)
- [ ] Preview tài liệu trực tiếp qua Cloudinary viewer trong dashboard
- [ ] **Duyệt toàn phần**: KYB → `VERIFIED`; Cinema → `ACTIVE`; email thông báo Brand Admin; ghi Audit Log
- [ ] **Từ chối**: nhập lý do bắt buộc; KYB → `REJECTED`; Cinema giữ `PENDING`; email phản hồi Brand Admin
- [ ] **Duyệt từng phần** (Infra-only): KYB → `CONDITIONALLY_APPROVED`; Cinema → `INFRA_READY`; ghi rõ điều kiện còn thiếu (ví dụ: giấy phép PCCC) — cho phép cấu hình hạ tầng nhưng chưa mở bán vé
- [ ] Brand Admin nộp bổ sung → KYB tạo version mới quay về `PENDING`; Super Admin duyệt lần cuối → `VERIFIED` / `ACTIVE`
- [ ] Ghi Audit Log cho mọi thao tác duyệt

---

### US-062: Quản lý người dùng nền tảng
**As a** Super Admin,  
**I want to** tìm kiếm, xem thông tin và quản lý trạng thái tài khoản người dùng,  
**so that** tôi có thể xử lý tranh chấp và ngăn chặn tài khoản lạm dụng.

**UC:** UC-033

**Acceptance Criteria:**
- [ ] Tìm kiếm user theo email hoặc số điện thoại (partial match)
- [ ] Xem: thông tin cá nhân, role, lịch sử hoạt động (đăng nhập, booking)
- [ ] Khóa tài khoản: `is_active = false`; revoke JWT session ngay lập tức
- [ ] Mở khóa tài khoản: `is_active = true`
- [ ] Gửi email link reset mật khẩu
- [ ] Ghi Audit Log cho mọi hành động trên tài khoản người dùng

---

### US-063: Xem và tra cứu Audit Log
**As a** Super Admin,  
**I want to** tra cứu lịch sử toàn bộ thay đổi trạng thái quan trọng trên hệ thống,  
**so that** tôi có thể điều tra sự cố, phát hiện bất thường và đáp ứng yêu cầu compliance.

**UC:** UC-034

**Acceptance Criteria:**
- [ ] Filter theo: entity type (Cinema / Brand / User / Booking / Promotion / Config), actor, khoảng thời gian
- [ ] Mỗi entry hiển thị: ai thực hiện, thực thể nào, trạng thái trước → sau, thời điểm chính xác
- [ ] Có thể search theo booking_id, brand_id, cinema_id
- [ ] Xuất log ra CSV để phục vụ kiểm toán nội bộ
- [ ] Log không thể bị xóa hoặc chỉnh sửa (append-only)
