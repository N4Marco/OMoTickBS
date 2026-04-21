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
| **Tiền điều kiện** | Brand Admin đã hoàn thành khai báo hạ tầng mẫu tại UC-026 (loại phòng, loại ghế); Cinema ở trạng thái `ACTIVE` |
| **Luồng chính** | 1. Cinema Manager vào `Quản lý Phòng` → 2. Bấm `Thêm phòng` → 3. Nhập: tên phòng, sức chứa, loại phòng, số hàng, số cột → 4. Chọn loại ghế và map vào từng vị trí (hàng·cột) hoặc đánh dấu ô trống là lối đi hoặc đánh dấu xám đậm là ghế hỏng kèm lý do để hiển thị cho khách → 5. Hệ thống tự động tính tổng sức chứa dựa trên sơ đồ → 6. Lưu |
| **Luồng thay thế** | Loại phòng hoặc loại ghế mong muốn không có trong danh sách → Manager phải yêu cầu Brand Admin cập nhật tại UC-026 hoặc tự cập nhật tùy permission mà brand gán cho. |
| **Hậu điều kiện** | Phòng chiếu được tạo thành công, sẵn sàng để lập lịch. Dữ liệu ghế đã được liên kết với Base Price từ Brand |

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
| **Tiền điều kiện** | Phim đã được phân bổ kèm chỉ tiêu nếu có (UC-022); Phòng chiếu đã có sơ đồ (UC-011). |
| **Luồng chính** | 1. Manager vào `Lập lịch chiếu` → 2. Chọn ngày cần lập lịch → 3. Chọn Phim: Hệ thống chỉ hiển thị các phim đang có trạng thái ASSIGNED tại rạp trong khoảng thời gian đó → 4. Theo dõi chỉ tiêu (Quota Tracker): Hệ thống hiển thị bảng tiến độ: "Phim A: Đã lập 0/5 suất yêu cầu"; "Yêu cầu đặc biệt: Ưu tiên phòng IMAX" → 5. Chọn Phòng & Giờ: <ul><li> Hệ thống lọc các phòng phù hợp với yêu cầu (nếu có).</li><li> Manager chọn khung giờ bắt đầu</li></ul> → 6. Hệ thống tự tính giờ kết thúc (+ thời gian dọn phòng) và kiểm tra xung đột → 7. Lưu suất chiếu. |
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

### UC-020: Đăng ký Brand

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Đối tác (P-06) muốn trở thành Brand Admin |
| **Tiền điều kiện** | User đã có tài khoản và đăng nhập thành công (UC-042) |
| **Luồng chính** | 1. User vào dashboard sau đăng nhập và chọn CTA `Đăng ký Brand` (MVP đề xuất đặt tại dashboard hoặc menu hồ sơ) → 2. Hệ thống hiển thị một form duy nhất gồm 3 phần: `Thông tin Brand`, `Tài liệu minh chứng`, `Điều khoản và xác nhận` → 3. User điền thông tin Brand cơ bản → 4. User tải lên các tài liệu minh chứng → 5. User tích xác nhận đã đọc và đồng ý điều khoản → 6. User bấm `Submit` → 7. Hệ thống tạo hồ sơ Brand mới với `status = PENDING`, gắn `owner_id` là user gửi đơn và đưa vào hàng đợi duyệt của admin. -> 8. Hiển thị request thành công kèm giới thiệu cài đặt sớm, nếu ok thì điều hướng sang UC-026 (Cấu hình hạ tầng). |
| **Luồng thay thế — Tên trùng** | `check-name` trả về `true` → hiển thị lỗi inline, block cho đến khi đổi tên. |
| **Luồng thay thế — Super Admin tự tạo** | Có thể bỏ qua step giấy tờ, tự gán sau; sau khi submit Brand tự động chuyển `ACTIVE` bỏ qua bước `PENDING`. |
| **Luồng thay thế — Thiếu dữ liệu** | Nếu thiếu thông tin Brand, thiếu tài liệu bắt buộc hoặc chưa tick điều khoản thì hệ thống hiển thị lỗi inline và không cho submit. |
| **Luồng thay thế — Đã có hồ sơ đang chờ** | Nếu user đã có 1 hồ sơ Brand `PENDING` thì hệ thống không cho tạo hồ sơ mới, thay vào đó điều hướng sang màn hình trạng thái hồ sơ hiện tại. |
| **Hậu điều kiện** | Hồ sơ Brand mới được tạo với `status = PENDING`; user chờ admin duyệt tại UC-035. |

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
| **Luồng chính (Hướng A: Phim → Rạp)** | <ul><li>1. Chọn phim trong `Phim Brand`</li><li>2. Bấm `Phân bổ cho rạp`</li><li>3. Chọn danh sách 1 hoặc nhiều cinema</li><li>4. Thiết lập chỉ tiêu chung/riêng nếu cần:<ul><li>Thời gian: Từ ngày... đến ngày...</li><li>Yêu cầu suất chiếu: Tối thiểu X suất/ngày</li><li>Yêu cầu đặc biệt: Ghi chú về việc ưu tiên phòng chiếu lớn hoặc loại ghế đặc biệt</li></ul></li><li>5. Xác nhận</li><li>6. Hệ thống tạo bản ghi `movie_cinema_assignment` với trạng thái `ASSIGNED`</li></ul> |
| **Luồng chính (Hướng B: Rạp → Phim)** | <ul><li>1. Vào chi tiết một rạp cụ thể trong `Chi nhánh rạp`</li><li>2. Chọn tab `Phim đang/sẽ chiếu`</li><li>3. Hệ thống hiển thị danh sách phim hiện có tại rạp và nút `Thêm phim từ Brand`</li><li>4. User xem danh sách phim thuộc Brand nhưng chưa được giao cho rạp này</li><li>5. Chọn phim và thực hiện bước thiết lập chỉ tiêu tương tự Hướng A</li></ul> |
| **Luồng thay thế** | Phim đã được giao trước đó cho rạp này và vẫn còn hiệu lực → Hệ thống báo `Phim đã được phân bổ`, cho phép cập nhật lại chỉ tiêu nếu cần. |
| **Hậu điều kiện** | Cinema Manager nhận được thông báo `Nhiệm vụ lập lịch mới`; Suất chiếu chỉ có thể được tạo (UC-013) trong khoảng thời gian đã được giao. |

#### Note1: Để hiện thực hóa logic này, bảng trung gian giữa Phim và Cinema không nên chỉ là bảng mapping đơn thuần mà cần chứa các metadata sau:
- **start_date / end_date**: Khoảng thời gian rạp được phép mở bán vé phim này.  
- **min_showtimes_per_day**: Con số để hệ thống kiểm soát (Validation) ở UC-013 (Lập lịch). Nếu Manager lập lịch ít hơn số này, hệ thống có thể cảnh báo.  
- **assignment_status**: Ví dụ `DRAFT`, `ASSIGNED`, `COMPLETED`.  
- **note**: Lưu các chỉ thị dạng description của Brand Admin xuống Cinema Manager.

#### Note2: Để xử lý việc "ấn vào chi tiết rạp mà thấy thiếu thì giao", đề xuất xử lý UI bên trong trang chi tiết rạp sẽ như sau:
- Tab `Phim đang khai thác`: Những phim rạp đang chiếu.
- Tab `Phim chưa phân bổ`: Đây là kết quả của phép MINUS (hoặc NOT IN) giữa Danh mục phim của Brand và Phim đã có tại Rạp. Brand Admin chỉ cần nhìn vào đây là biết rạp này đang "hụt" phim gì so với cả chuỗi để bấm `Giao ngay` là Modal thực thi luồng phân bổ.
---

### UC-023: Nộp hồ sơ KYB cho rạp chi nhánh mới

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Brand Admin (P-04) |
| **Tiền điều kiện** | Brand ở trạng thái `ACTIVE` |
| **Luồng chính** | 1. Vào `Quản lý Rạp` → 2. Bấm `Thêm rạp mới` → 3. Nhập thông tin rạp: tên, địa chỉ, tỉnh thành, tọa độ, hotline → 4. Upload hồ sơ pháp lý (Cloudinary) → 5. Gửi hồ sơ để duyệt → 6. Cinema ở trạng thái `PENDING` -> 7. Hiển thị request thành công kèm giới thiệu cài đặt sớm, nếu ok thì điều hướng sang UC-026 (Cấu hình hạ tầng). |
| **Hậu điều kiện** | Cinema mới được tạo với trạng thái `PENDING`; Hồ sơ KYB gửi đến queue duyệt của Super Admin |

---

### UC-024: Quản lý tài khoản Cinema Manager

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Brand Admin (P-04) |
| **Tiền điều kiện** | Brand đã có cinema |
| **Luồng chính** | 1. Vào "Quản lý Nhân sự" → 2. Tạo tài khoản mới và gán role `CINEMA_MANAGER` → 3. Chỉ định phạm vi: gắn với cinema cụ thể |
| **Hậu điều kiện** | User mới có thể đăng nhập Dashboard với phạm vi cinema được gán |

---

### UC-025: Xem dashboard tổng Brand

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Brand Admin (P-04) |
| **Tiền điều kiện** | Brand đã `ACTIVE`; actor được gán role `BRAND_ADMIN` theo brand |
| **Luồng chính** | 1. Brand Admin vào dashboard của brand → 2. Chọn khoảng thời gian hoặc cụm rạp cần xem → 3. Hệ thống hiển thị doanh thu tổng, số lượng rạp thuộc nhánh, phim đang khai thác và danh sách các cụm rạp → 4. Brand Admin chọn từng cụm rạp để xem chi tiết sâu hơn. |
| **Hậu điều kiện** | Brand Admin có góc nhìn tổng quan để điều hành brand trong MVP |

---

### UC-026: Khai báo tài nguyên và Tiêu chuẩn rạp (Onboarding Infrastructure)

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Brand Admin (P-04), Cinema Manager (P-03) |
| **Tiền điều kiện** | Cinema đang ở trạng thái DRAFT/PENDING/ACTIVE; actor được gán role `BRAND_ADMIN` theo brand hoặc có role `CINEMA_MANAGER` có scope của Brand |
| **Luồng chính** | <ul><li>1. Định nghĩa danh mục Loại phòng: Chọn từ template của Brand hoặc tạo mới (ví dụ: Cinema 1 này có 5 phòng Standard, 2 phòng IMAX, 1 phòng Gold Class).</li><li>2. Định nghĩa danh mục Loại ghế: Khai báo các loại ghế sẽ có trong cinema này (Standard, VIP, Sweetbox, Bed).</li><li>3. Thiết lập bảng giá cơ sở (Base Price): Quy định giá gốc cho từng loại ghế/loại phòng tại chi nhánh này (vì mỗi tỉnh thành/chi nhánh có thể có giá khác nhau).</li><li>4. Xác nhận hoàn tất khai báo hạ tầng.</li></ul> |
| **Hậu điều kiện** | Rạp thiết lập infra thành công |

#### Note1: Hướng dẫn xử lý các trạng thái:
- Có 3 trạng thái tương ứng với các trường hợp, một là lúc họ có báo cáo từ chi nhánh đang mở dự kiến infra thì họ cũng đang tạo draft mẫu đăng ký, khi thay đổi infra thực tế thì họ có thể vào cấu hình đang draft để sửa một cách tiện lợi, hai là khi đang chờ duyệt cũng cho phép luồng, ba là họ muốn cinema manager tự cấu hình thì sẽ gán quyền cho cinema manager họ tự vào setup ghế sau (cái này tùy quy trình làm việc của cinema)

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
| **Tiền điều kiện** | Có hồ sơ Brand ở trạng thái `PENDING` từ UC-020 |
| **Luồng chính** | 1. Vào "Duyệt Brand" → 2. Chọn hồ sơ → 3. Xem 2 nhóm dữ liệu đã gửi: `Thông tin Brand`, `Tài liệu minh chứng` → 4A. Nếu hợp lệ, admin bấm `Approve` → 5A. Hệ thống chuyển Brand sang `ACTIVE`, gán thêm role `BRAND_ADMIN` cho `owner_id`, gửi thông báo và ghi audit log → 4B. Nếu chưa hợp lệ, admin bấm `Reject`, nhập lý do → 5B. Hệ thống cập nhật kết quả review và gửi phản hồi cho người nộp. |
| **Luồng thay thế** | Người nộp chỉnh sửa theo phản hồi và tạo lần gửi mới sau khi hồ sơ cũ đã được xử lý xong. |
| **Hậu điều kiện** | Duyệt: Brand `ACTIVE`, user nộp hồ sơ trở thành `BRAND_ADMIN`. Từ chối: hồ sơ `REJECTED`, user nhận được lý do để nộp lại. |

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
| UC-020 | Đăng ký Brand | User đã đăng nhập | P0 |
| UC-021 | Pull phim về catalog | Brand Admin | P0 |
| UC-022 | Phân bổ phim cho cinema | Brand Admin | P0 |
| UC-023 | Nộp hồ sơ KYB rạp mới | Brand Admin | P0 |
| UC-024 | Quản lý Cinema Manager | Brand Admin | P1 |
| UC-025 | Xem dashboard tổng Brand | Brand Admin | P1 |
| UC-031 | Push phim lên nền tảng | Super Admin | P0 |
| UC-032 | Duyệt hồ sơ KYB (Cinema) | Super Admin | P0 |
| UC-033 | Quản lý người dùng | Super Admin | P1 |
| UC-034 | Xem Audit Log | Super Admin | P1 |
| UC-035 | Duyệt đăng ký Brand | Super Admin | P0 |
| UC-041 | Đăng ký tài khoản | Guest | P0 |
| UC-042 | Đăng nhập | All staff + Member | P0 |
| UC-043 | Đổi điểm lấy voucher | Member | P1 |
| UC-044 | Áp dụng voucher | Member | P1 |
