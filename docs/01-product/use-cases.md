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
| **Luồng chính** | 1. User chọn phim từ kết quả tìm kiếm hoặc từ item trang chủ → 2. Hệ thống hiển thị: poster, tên, thể loại, thời lượng, giới hạn tuổi, mô tả, trailer URL, danh sách suất chiếu theo rạp → 3. User chọn suất chiếu để tiến hành đặt vé |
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
| **Hậu điều kiện** | Booking record ở trạng thái `PENDING`; Voucher bị khóa tạm thời |

---

### UC-006: Thanh toán

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Guest (P-01), Member (P-02) |
| **Tiền điều kiện** | Booking record ở trạng thái `PENDING` |
| **Luồng chính** | 1. Hệ thống tạo payment request và chuyển hướng đến trang payment gateway (VNPay / MoMo / ZaloPay) → 2. User hoàn thành thanh toán trên trang gateway → 3. Gateway gửi webhook về hệ thống → 4. Hệ thống xác minh chữ ký webhook → 5. Cập nhật booking → `CONFIRMED`; cập nhật ghế → `BOOKED` -> 6A. Chuyển trang hiển thị vé vừa đặt kèm QR Code → 6B. Gửi vé và QR Code qua email → 6C. Nếu Member: Tích điểm Loyalty dựa trên tổng tiền thanh toán thực tế theo tỷ lệ cố định của hệ thống (Ví dụ: 10.000 VNĐ = 1 điểm) |
| **Luồng thay thế — Thất bại** | Gateway trả về thất bại → booking → `FAILED`; Chuyển modal fail kèm lý do không chuyển trang; seat hold được giải phóng |
| **Luồng thay thế — Timeout** | Sau 15 phút không có webhook → job tự động release seat hold; booking → `EXPIRED` |
| **Hậu điều kiện** | Booking `CONFIRMED`; QR Code gửi đến email; Nếu Member: điểm được cộng |

#### Lưu ý: Nếu guest booking thì vẫn lưu DB như thường nhưng:
Sau thanh toán thành công
Backend tạo one-time guest access token ngắn hạn (15 phút):
/booking/success?accessToken=...
Frontend dùng token này gọi API xem chi tiết ngay.
Token hết hạn thì muốn xem lại phải:
email + OTP (UC-007)

---

### UC-007: Xem lịch sử đặt vé

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Member (P-02), Guest (P-01) |
| **Tiền điều kiện** | Không cần |
| **Luồng chính (Member)** | 1. Member vào trang "Lịch sử vé" → 2. Hệ thống hiển thị danh sách các booking đã thực hiện (thành công, thất bại, hết hạn) → 3. Member có thể click vào từng booking để xem chi tiết và tái hiển thị mã QR |
| **Luồng chính (Guest)** | 1. Guest vào trang "Lịch sử vé" → 2. Hệ thống hiển thị form gồm 2 input: email + OTP -> 3.Người dùng ấn nút gửi cạnh input otp để lấy mã về email, countdown 60s gửi lại -> 4A. Người dùng nhập otp đúng thì hiển thị list ở dưới form -> 4B. Người dùng nhập sai thì hiển thị inline error -> 5. Có thể ấn gửi lại nếu hết countdown |
| **Hậu điều kiện** | Guest xem được lịch sử |

---

### UC-008: Gửi lại vé qua email

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Guest (P-01), Member (P-02) |
| **Tiền điều kiện** | Booking ở trạng thái `CONFIRMED` |
| **Luồng chính (Member)** | 1. Member vào trang vé đã đặt -> 2. Chọn vé trong list -> 3. Bấm gửi lại ở item tương ứng -> 4. Hệ thống validate nếu qua thời gian chiếu phim rồi thì không gửi lại nữa, nếu chưa đến hoặc trong thời gian chiếu phim thì gửi lại được |
| **Luồng chính (Guest)** | 1. Guest vào trang vé đã đặt, thao tác như UC 007 -> 2. Bấm gửi lại ở item tương ứng -> 4. Hệ thống validate nếu qua thời gian chiếu phim rồi thì không gửi lại nữa, nếu chưa đến hoặc trong thời gian chiếu phim thì gửi lại được |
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

### UC-013: Lập lịch chiếu phim

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Cinema Manager (P-03) |
| **Tiền điều kiện** | Phim đã được phân bổ kèm chỉ tiêu nếu có (UC-022); Phòng chiếu đã có sơ đồ (UC-011). |
| **Luồng chính** | 1. Manager vào `Lập lịch chiếu` → 2. Chọn ngày cần lập lịch → 3. Chọn Phim: Hệ thống chỉ hiển thị các phim đang có trạng thái ASSIGNED tại rạp trong khoảng thời gian đó → 4. Theo dõi chỉ tiêu (Quota Tracker): Hệ thống hiển thị bảng tiến độ: "Phim A: Đã lập 0/5 suất yêu cầu"; Hệ thống hiển thị ghi chú/chỉ thị đặc biệt từ Brand Admin (nếu có) → 5. Chọn Phòng & Giờ: <ul><li> Hệ thống lọc các phòng phù hợp với yêu cầu (nếu có).</li><li> Manager chọn khung giờ bắt đầu</li></ul> → 6. Hệ thống tự tính giờ kết thúc (+ thời gian dọn phòng) và kiểm tra xung đột → 7. Lưu suất chiếu. |
| **Luồng thay thế** | Trùng phòng chiếu → cảnh báo và không cho lưu |
| **Hậu điều kiện** | Suất chiếu được tạo, ghế khởi tạo trạng thái `AVAILABLE` |

---

### UC-014: Quản lý Khuyến mãi và Sự kiện

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Brand Admin (Chính P-04), Cinema Manager (Người đề xuất P-03) |
| **Tiền điều kiện** | Brand/Cinema ở trạng thái `ACTIVE` |
| **Luồng chính (Brand Admin)** | 1. Brand Admin vào `Quản lý Marketing Tổng` -> 2. Thiết lập nội dung khuyến mãi (Mức giảm, Phim áp dụng, Loại ghế...) -> 3. Chọn Phạm vi (Scope): Chọn danh sách các rạp được áp dụng (Chọn `Tất cả` hoặc tick từng rạp) -> 4. Kích hoạt trực tiếp. |
| **Luồng chính (Cinema Manager)** | 1. Cinema Manager vào `Đề xuất Khuyến mãi Local` -> 2. Nhập thông tin sự kiện và lý do đề xuất (ví dụ: "Khai trương trung tâm thương mại cạnh rạp") -> 3. Hệ thống lưu trạng thái `PENDING` -> 4. Brand Admin nhận thông báo, xem xét và bấm Approve hoặc Reject kèm lý do -> 5. Lưu log cho Cinema Manager xem status, lý do nếu là reject. |
| **Hậu điều kiện** | Sự kiện chỉ có hiệu lực tại các rạp đã được phê duyệt/chỉ định; Dữ liệu được ghi nhận vào `promotion_id` để báo cáo |

#### Note1: Để hỗ trợ mô hình phân quyền này, hệ thống cần 3 lớp bảo vệ:
- Cờ phân quyền (Permission Toggles): Trong bảng cấu hình Brand, có một thuộc tính: allow_cinema_promotion (Boolean).Nếu là False: Nút "Tạo khuyến mãi" ở Dashboard của Cinema Manager sẽ bị ẩn hoặc vô hiệu hóa.
- Hạn mức phê duyệt (Approval Threshold): Nếu Brand Admin cho phép, thêm lựa chọn cài đặt: "Bất kỳ khuyến mãi nào giảm > .../vé hoặc tổng ngân sách > ... thì bắt buộc phải qua Brand Admin duyệt".
- Hệ thống Audit Log: Mọi thay đổi về giá hoặc khuyến mãi phải ghi rõ: Ai tạo? Ai duyệt? Thời điểm nào?

---

### UC-015: Xem báo cáo doanh thu suất chiếu

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Cinema Manager (P-03), Brand Admin (P-04) |
| **Tiền điều kiện** | Hệ thống có ít nhất một suất chiếu đã hoàn thành hoặc đang mở bán; Có giao dịch ở trạng thái `CONFIRMED` |
| **Luồng chính** | 1. Actor truy cập Dashboard báo cáo. -> 2. Chọn phạm vi và thời gian:<ul><li>Cinema Manager: Chỉ xem dữ liệu của rạp mình quản lý</li><li>Brand Admin: Chọn xem tổng thể chuỗi hoặc lọc theo từng chi nhánh cụ thể</li></ul> -> 3. Hệ thống hiển thị các chỉ số chính (KPIs):<ul><li>Tổng doanh thu (Gross Revenue): Tổng tiền vé bán được</li><li>Số lượng vé (Ticket Count): Tổng số vé đã xuất</li><li>Tỷ lệ lấp đầy (Occupancy Rate): (Số ghế đã bán / Tổng sức chứa) x 100%</li></ul> -> 4. Hệ thống hiển thị biểu đồ/bảng breakdown: <ul><li>Theo phim: Doanh thu của từng phim so với chỉ tiêu đã giao (UC-022)</li><li>Theo loại phòng: Hiệu quả của phòng IMAX so với phòng Standard (UC-026)</li><li>Theo loại ghế: Tỷ lệ khách chọn ghế VIP vs. ghế Thường</li></ul> -> 5. Actor thực hiện xuất báo cáo (Excel/PDF) nếu cần. |
| **Hậu điều kiện** | Quản lý nắm bắt được tình hình kinh doanh để điều chỉnh lịch chiếu (UC-013) hoặc yêu cầu phân bổ phim mới (UC-022) |

#### Note1: Các chỉ số cần làm rõ cho MVP - Để báo cáo thực sự có giá trị cho việc điều hành chuỗi rạp tại Việt Nam, hệ thống cần tính toán các dữ liệu sau:
1. Chỉ số lấp đầy (Occupancy Rate) theo khung giờ
Đây là chỉ số quan trọng nhất để Brand Admin/Cinema Manager thực hiện UC-013 (Lập lịch).
Mục tiêu: Biết được khung giờ nào khách đông (ví dụ: 19h - 21h) để ưu tiên các phim bom tấn vào phòng lớn nhất.
Logic: Hệ thống tính toán trung bình cộng tỷ lệ lấp đầy của tất cả suất chiếu trong một khoảng thời gian nhất định.
2. Đối soát doanh thu theo phương thức thanh toán
Vì hệ thống tích hợp nhiều cổng thanh toán (VNPay, MoMo, ZaloPay) ở UC-006, báo cáo cần bóc tách con số này.
Nội dung: Doanh thu qua cổng A, cổng B, và tiền mặt.
Mục đích: Giúp kế toán đối soát tiền về tài khoản ngân hàng của Brand.
3. Báo cáo tuân thủ chỉ tiêu (Assignment Compliance)
Kết nối trực tiếp với UC-022 để đánh giá Cinema Manager.
Chỉ số: Tỷ lệ hoàn thành số suất chiếu tối thiểu được giao.
Cảnh báo: Nếu rạp nào liên tục không đạt số suất chiếu Brand Admin yêu cầu, hệ thống sẽ đánh dấu đỏ trên Dashboard của Brand Admin.

#### Note2: Gợi ý hiển thị UI cho Dashboard (MVP)
Để scannable (dễ nhìn nhanh), Dashboard nên chia làm 2 tầng dữ liệu:
Tầng 1 (Counter Card): 3-4 ô số lớn hiển thị: Tổng doanh thu, Tổng vé, Tỷ lệ lấp đầy trung bình, và Phim ăn khách nhất trong ngày.
Tầng 2 (Bảng chi tiết): Danh sách các suất chiếu sắp tới hoặc vừa diễn ra kèm trạng thái: "Phim A - 19:00 - Phòng 1 - Lấp đầy 85% - Doanh thu: 5.500.000đ".

---

### UC-016: Check-in và In vé vật lý/Hóa đơn

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Nhân viên bán vé (P-07) |
| **Tiền điều kiện** | Booking ở trạng thái `CONFIRMED`; Khách hàng cung cấp mã QR hoặc Booking ID |
| **Luồng chính** | 1. Nhân viên sử dụng thiết bị (máy quét hoặc web) để quét mã QR từ điện thoại khách hàng hoặc nhập mã Booking ID → 2. Hệ thống xác thực:<ul><li>Kiểm tra trạng thái vé (phải là CONFIRMED)</li><li>Kiểm tra suất chiếu (phải là suất chưa diễn ra hoặc đang diễn ra)</li></ul> -> 3. Hệ thống hiển thị thông tin chi tiết: Tên phim, Phòng, Số ghế, Tổng tiền → 4. Nhân viên bấm Xác nhận Check-in → 5. Hệ thống thực hiện:<ul><li>Cập nhật trạng thái Booking sang CHECKED_IN</li><li>Ghi nhận staff_id và thời gian thực hiện để đối soát</li></ul> -> 6. Lệnh in được gửi xuống máy in nhiệt tại rạp để xuất vé vật lý/hóa đơn cho khách |
| **Luồng thay thế — Đã Check-in** | Vé đã có trạng thái CHECKED_IN → Hệ thống báo đỏ: "Vé đã được sử dụng lúc [giờ] bởi nhân viên [tên]" → Ngăn chặn gian lận |
| **Luồng thay thế — Sai rạp** | Khách mang vé rạp A sang rạp B để check-in → Hệ thống báo lỗi: "Vé không thuộc chi nhánh này" |
| **Hậu điều kiện** | Khách hàng nhận được vé vật lý để vào phòng chiếu; Báo cáo doanh thu (UC-015) ghi nhận suất chiếu đã có khách vào rạp thực tế |

---

## Nhóm 3: Quản lý Chuỗi Rạp (Brand Management)

### UC-020: Đăng ký Brand

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Đối tác (P-06) muốn trở thành Brand Admin |
| **Tiền điều kiện** | User đã có tài khoản và đăng nhập thành công (UC-042) |
| **Luồng chính** | 1. User vào dashboard sau đăng nhập và chọn CTA `Đăng ký Brand` (MVP đề xuất đặt tại dashboard hoặc menu hồ sơ) → 2. Hệ thống hiển thị một form duy nhất gồm 3 phần: `Thông tin Brand`, `Tài liệu minh chứng`, `Điều khoản và xác nhận` → 3. User điền thông tin Brand cơ bản, gồm cả điền chính sách pháp lý của brand → 4. User tải lên các tài liệu minh chứng → 5. User tích xác nhận đã đọc và đồng ý điều khoản → 6. User bấm `Submit` → 7. Hệ thống tạo hồ sơ Brand mới với `status = PENDING`, gắn `owner_id` là user gửi đơn và đưa vào hàng đợi duyệt của admin. -> 8. Hiển thị request thành công kèm giới thiệu cài đặt sớm, nếu ok thì điều hướng sang UC-026 (Cấu hình hạ tầng). |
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

### UC-023: Nộp hồ sơ KYB cho rạp mới

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Brand Admin (P-04) |
| **Tiền điều kiện** | Brand ở trạng thái `ACTIVE` |
| **Luồng chính** | 1. Vào `Quản lý Rạp` → 2. Bấm `Thêm rạp mới` → 3. Nhập thông tin rạp: tên, địa chỉ, tỉnh thành, tọa độ, hotline → 4. Upload hồ sơ pháp lý (Cloudinary) → 5. Gửi hồ sơ để duyệt → 6. Cinema ở trạng thái `PENDING` kèm cờ `is_primary` nếu là rạp đầu -> 7. Hiển thị request thành công kèm giới thiệu cài đặt sớm, nếu ok thì điều hướng sang UC-026 (Cấu hình hạ tầng) |
| **Hậu điều kiện** | Cinema mới được tạo với trạng thái `PENDING` và cờ `is_primary` được xác định chính xác; Hồ sơ KYB gửi đến queue duyệt của Super Admin |

---

### UC-024: Quản lý Nhân sự cấp quản lý (Cinema Manager)

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Brand Admin (P-04) |
| **Tiền điều kiện** | Brand ở trạng thái `ACTIVE`; Tài khoản Brand Admin có quyền quản lý nhân sự. |
| **Luồng chính (Tạo, cập nhật)** | 1. Vào Quản lý Nhân sự → 2. Chọn Thêm Manager → 3. Nhập thông tin: Họ tên, Email (định danh), Số điện thoại → 4. Gán phạm vi (Scope Assignment): Chọn rạp cụ thể trong danh sách của Brand mà Manager này sẽ quản lý → 5. Hệ thống gửi email kích hoạt/mật khẩu tạm thời → 6. Ghi log tạo tài khoản kèm brand_id và cinema_id |
| **Luồng phụ (Khóa/Mở khóa)** | 1. Tìm kiếm Manager trong danh sách → 2. Chọn Khóa tài khoản (ví dụ: khi nhân sự nghỉ việc hoặc vi phạm) → 3. Hệ thống cập nhật trạng thái is_active = false → 4. Mọi phiên đăng nhập hiện tại của Manager đó bị hủy ngay lập tức (Revoke JWT) -> 5. Ghi log |
| **Luồng phụ (Reset mật khẩu)** | Brand Admin có thể kích hoạt tính năng "Gửi link reset mật khẩu" cho Manager trong trường hợp họ quên hoặc cần bàn giao gấp. |
| **Hậu điều kiện** | Cinema Manager có thể đăng nhập và chỉ thấy/thao tác trên dữ liệu rạp được gán |

---

### UC-025: Xem dashboard tổng Brand

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Brand Admin (P-04) |
| **Tiền điều kiện** | Brand đã `ACTIVE`; actor được gán role `BRAND_ADMIN` theo brand; Có dữ liệu phát sinh từ ít nhất một chi nhánh. |
| **Luồng chính** | 1. Actor truy cập Dashboard Tổng. 2. Bộ lọc cấp cao (Global Filter): Chọn khoảng thời gian, nhóm rạp (theo tỉnh thành/miền) hoặc chọn rạp cụ thể. 3. Hệ thống hiển thị 4 tầng dữ liệu chiến lược:<ul><li>Tầng 1: Sức khỏe tài chính chuỗi (Financial Health)</li><li>Tầng 2: Hiệu suất danh mục phim (Movie Portfolio)</li><li>Tầng 3: Xếp hạng và Đối sánh chi nhánh (Cinema Ranking)</li><li>Tầng 4: Giám sát tuân thủ chỉ tiêu (Compliance Tracking)</li></ul> 4. Actor click vào từng rạp hoặc phim để xem sâu (Drill-down) chi tiết báo cáo tại UC-015. |
| **Hậu điều kiện** | Brand Admin đưa ra quyết định điều phối phim, thay đổi giá cơ bản hoặc điều chỉnh kế hoạch marketing |

#### Note1: Chi tiết các tầng dữ liệu (Data Layers) cho Brand Admin
1. Tầng sức khỏe tài chính (Financial Health)
Thay vì chỉ xem tổng tiền, Brand Admin cần thấy được xu hướng và cơ cấu:
Doanh thu thuần vs. Mục tiêu: So sánh doanh thu thực tế với chỉ tiêu đề ra cho tháng/quý.
Cơ cấu doanh thu theo loại ghế/phòng: Tỷ lệ đóng góp của phòng cao cấp (IMAX, Gold Class) vào tổng lợi nhuận.
Hiệu suất Rạp chính (Primary Cinema): Sử dụng rạp chính làm mốc (benchmark) để so sánh với trung bình toàn chuỗi.
2. Tầng hiệu suất danh mục phim
Giúp Brand Admin biết phim nào đang "nuôi" rạp:
Market Share bên trong Brand: Phim A chiếm bao nhiêu % tổng doanh thu của chuỗi.
Doanh thu trên mỗi suất chiếu (Revenue Per Show): Chỉ số này quan trọng hơn tổng tiền để biết phim nào đang hiệu quả nhất trong việc sử dụng tài nguyên phòng chiếu.
3. Tầng đánh giá tiềm năng
Bản đồ nhiệt (Heatmap): Doanh thu theo khu vực địa lý (Tỉnh/Thành phố) để đánh giá tiềm năng mở rộng chi nhánh mới.
4. Tầng giám sát tuân thủ — CỰC KỲ QUAN TRỌNG
Đây là nơi Brand Admin kiểm soát việc thực thi các lệnh đã giao ở UC-022:
Tỷ lệ lấp đầy tối thiểu: Danh sách các rạp không đạt tỷ lệ lấp đầy 20% dù đã được giao phim hot.
Vi phạm chỉ tiêu lập lịch: Danh sách các Cinema Manager lập lịch ít hơn số suất chiếu tối thiểu (min_showtimes_per_day) mà Brand đã yêu cầu.
Cảnh báo lý do giải trình: Hiển thị các "Lý do giải trình" mà Manager đã nhập ở UC-013 khi họ buộc phải lập lịch sai chỉ tiêu.

#### Note2: Gợi ý kỹ thuật Database:
Để Dashboard này chạy mượt mà trên lượng dữ liệu lớn toàn quốc, nên cân nhắc sử dụng:
- Materialized Views: Để tính toán sẵn các con số tổng hợp (Aggregation) theo ngày, tránh việc mỗi lần mở Dashboard là Database phải quét lại toàn bộ bảng BOOKINGS hàng triệu bản ghi.
- Window Functions (RANK(), SUM() OVER): Để thực hiện các báo cáo xếp hạng và tính toán tỷ trọng % ngay trong câu lệnh SQL một cách tối ưu.
- Partitioning: Phân vùng bảng dữ liệu theo brand_id hoặc created_at để tăng tốc độ truy vấn khi Brand Admin lọc theo thời gian.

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

---

### UC-027: Thay đổi Rạp chính (Change Primary Cinema)

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Brand Admin (P-04) |
| **Tiền điều kiện** | Brand có ít nhất 2 chi nhánh rạp; Brand đang ở trạng thái ACTIVE |
| **Luồng chính** | 1. Vào Quản lý Rạp → 2. Hệ thống hiển thị danh sách rạp kèm nhãn Primary tại rạp hiện tại. → 3. Chọn rạp mới muốn đặt làm chính → 4. Bấm Thiết lập làm Rạp chính. → 5. Hệ thống hiển thị cảnh báo về việc các thiết lập mặc định sẽ thay đổi. → 6. User xác nhận. → 7. Hệ thống thực hiện giao dịch (Transaction):<ul><li>Tìm rạp cũ có is_primary = true → cập nhật thành false.</li><li>Cập nhật rạp mới is_primary = true</li></ul> → 8. Ghi log thay đổi vào Audit Log |
| **Hậu điều kiện** | Cờ is_primary được hoán đổi thành công; Mọi thiết lập kế thừa (Template) từ sau thời điểm này sẽ lấy từ rạp mới |

---

### UC-028: Cấu hình Tham số và Chính sách Vận hành (Brand Workflow Configuration)

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Brand Admin (P-04) |
| **Tiền điều kiện** | Brand ở trạng thái `ACTIVE` |
| **Luồng chính** | 1. Truy cập nhanh: Actor mở Panel Cấu hình từ bất kỳ màn hình quản trị nào (thông qua Global Settings Drawer hoặc Contextual Modal). 2. Hệ thống hiển thị các tham số: <ul><li>Thời gian giữ ghế</li>Số ghế tối đa/lần đặt<li>... các config có default value khác được liệt kê trong tài liệu usecases này</li></ul> 3. Actor chỉnh sửa các giá trị. 4. Xác nhận & Áp dụng: Hệ thống lưu vào bảng brand_configs và áp dụng kể từ ngày hôm sau cho toàn chuỗi. |
| **Luồng thay thế** | Khôi phục mặc định: Actor chọn "Reset to System Default" để quay về thông số mặc định của nền tảng |
| **Hậu điều kiện** | Mọi Use Case liên quan sẽ hoạt động dựa trên tham số mới này |

#### Note1: Các configs có thể là:
SEAT_HOLD_TTL: Mặc định 15 phút.
MAX_SEATS_PER_ORDER: Mặc định 8 ghế.
BLOCK_SINGLE_SEAT_AT_EDGE: Không cho chừa 1 ghế ngoài rìa
BLOCK_SINGLE_SEAT_IN_MIDDLE: Không cho chừa 1 ghế giữa 2 nhóm
IGNORE_BLOCK_WHEN_OCCUPANCY_LESS_THAN: Suất ít khách < x (% hoặc số ghế)  thì bỏ rule
IGNORE_RULE_BEFORE_SHOWTIME: Sát giờ chiếu < x (minute) thì bỏ rule
SEAT_TYPE_ROW_EXEMPT: Mảng chứa loại ghế không áp dụng
CLEANING_BUFFER_TIME: Thời gian dọn phòng giữa 2 suất (ví dụ: 15-20 phút).
AUTO_APPROVE_PROMOTION: Nếu True, Cinema Manager tạo là chạy ngay.

---

### UC-029: Quản lý tài khoản Nhân viên bán vé (Ticket Staff)

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Brand Admin (P-04) hoặc Cinema Manager (P-03) (tùy cấu hình tại UC-028). |
| **Tiền điều kiện** | Rạp (Cinema) đang ở trạng thái `ACTIVE` |
| **Luồng chính** | 1. Actor truy cập Quản lý Nhân viên Rạp → 2. Nhập thông tin nhân viên: Họ tên, Username/Email, Mã nhân viên → 3. Hệ thống tự động gán Role `TICKET_STAFF` và gán Scope vào rạp hiện hành → 4. Thiết lập trạng thái ban đầu là `ACTIVE` |
| **Luồng thay thế** | Nếu Cinema Manager tạo nhưng Brand Admin đã tắt quyền này tại UC-028: Hệ thống ẩn nút "Thêm nhân viên" hoặc báo lỗi phân quyền |
| **Hậu điều kiện** | Nhân viên bán vé có thể đăng nhập vào ứng dụng dành cho nhân viên (Staff App/Web) tại rạp |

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

### UC-036: Quản lý Voucher Hệ thống (System Voucher Management)

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Super Admin (P-05) |
| **Tiền điều kiện** | Tài khoản có role `SUPER_ADMIN` |
| **Luồng chính** | 1. Vào Quản lý Voucher Hệ thống → 2. Chọn Thêm loại Voucher → 3. Nhập metadata:<ul><li>Tên voucher: (Ví dụ: "Voucher Hệ thống 20k")</li><li>Giá trị giảm trừ: (Ví dụ: 20.000 VNĐ)</li><li>Số điểm cần đổi: (Ví dụ: 200 điểm)</li><li>Thời hạn sử dụng: (Ví dụ: 30 ngày kể từ ngày đổi)</li><li>Mô tả: Quy định áp dụng toàn sàn</li></ul> -> 4. Thiết lập Trạng thái: ACTIVE (để hiển thị trong kho đổi điểm) hoặc INACTIVE (tạm ẩn). → 5. Lưu cấu hình. |
| **Luồng thay thế** | Dừng phát hành: Admin có thể chuyển trạng thái sang INACTIVE đối với các loại voucher không còn muốn cho Member đổi nữa |
| **Hậu điều kiện** | Loại voucher mới xuất hiện trong danh sách "Đổi voucher" của Member tại UC-043 |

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

### UC-043: Member đổi điểm lấy Voucher hệ thống (do Super Admin phát hành)

| Thuộc tính | Nội dung |
|---|---|
| **Actor** | Member (P-02) |
| **Tiền điều kiện** | Member có ≥ min value điểm trong loyalty account |
| **Luồng chính** | Voucher này có giá trị giảm trừ trực tiếp trên tổng đơn hàng khi đặt vé tại bất kỳ Brand nào trên nền tảng 1. Vào "Điểm & Voucher" → 2. Xem số điểm hiện tại → 3. Chọn "Đổi voucher" → 4. Chọn mệnh giá voucher (100pt = 10.000 VNĐ; 200pt = 20.000 VNĐ...) → 5. Xác nhận → 6. Điểm bị trừ; Voucher được tạo với thời hạn 30 ngày |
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
