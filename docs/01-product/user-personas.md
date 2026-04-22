# User Personas — OMoTickBS

> 5 personas đại diện cho toàn bộ tập người dùng của hệ thống. Mọi Use Case, User Story và thiết kế UX đều phải truy vết được về ít nhất một persona dưới đây.

---

## P-01: Khách Vãng Lai (Guest Booker)

**Tên đại diện:** Minh Trí, 24 tuổi, nhân viên văn phòng TP.HCM

**Mô tả:**
Minh Trí muốn xem phim cuối tuần cùng bạn bè. Anh không muốn tạo tài khoản chỉ để mua 2 vé xem phim. Anh tra Google "mua vé CGV Galaxy online", vào website, chọn phim → chọn ghế → trả tiền → nhận vé qua Gmail. Toàn bộ luồng phải xong trong 5 phút.

**Mục tiêu chính:**
- Mua vé nhanh, không cần tạo tài khoản
- Nhận vé điện tử có QR Code qua email
- Xem sơ đồ ghế để chọn vị trí ưng ý

**Điểm đau (Pain Points):**
- Không muốn bị bắt buộc tạo tài khoản
- Ghét các bước checkout dài dòng
- Lo ngại về bảo mật thông tin cá nhân

**Hành vi kỹ thuật:**
- Chủ yếu dùng điện thoại di động (Mobile Web)
- Thanh toán bằng MoMo hoặc ZaloPay
- Không đăng nhập; không lưu lịch sử

**Kỳ vọng hệ thống:**
- Form đặt vé tối giản: chỉ cần email + số điện thoại
- Thời gian giữ ghế đủ để hoàn thành thanh toán (15 phút)
- Email vé đến trong vòng 30 giây sau khi thanh toán

---

## P-02: Thành Viên Đăng Ký (Registered Member)

**Tên đại diện:** Lan Anh, 28 tuổi, kỹ sư phần mềm

**Mô tả:**
Lan Anh xem phim ít nhất 2-3 lần mỗi tháng. Cô muốn tích điểm qua mỗi lần mua vé để dùng voucher giảm giá, và muốn xem lại lịch sử các phim đã xem. Cô sẵn sàng tạo tài khoản nếu cảm thấy có lợi ích rõ ràng.

**Mục tiêu chính:**
- Tích lũy điểm và đổi voucher
- Áp dụng discount dành riêng cho thành viên
- Xem lịch sử giao dịch và vé đã mua
- Quản lý thông tin cá nhân và thông báo

**Điểm đau (Pain Points):**
- Hay quên mất voucher đang có
- Muốn biết điểm của mình bao nhiêu trước khi đặt vé
- Không muốn điều hướng phức tạp để áp dụng discount

**Hành vi kỹ thuật:**
- Dùng cả Desktop và Mobile Web
- Đăng nhập thường xuyên (sesssion kéo dài)
- Thanh toán qua VNPay (Internet Banking)

**Kỳ vọng hệ thống:**
- Hiển thị điểm hiện tại ngay trên trang đặt vé
- Gợi ý voucher phù hợp khi checkout
- Lịch sử vé dễ tra cứu, có filter theo tháng / rạp

---

## P-03: Cinema Manager (Quản lý Rạp)

**Tên đại diện:** Thanh Hòa, 35 tuổi, Quản lý Rạp Galaxy Quang Trung

**Mô tả:**
Thanh Hòa chịu trách nhiệm toàn bộ vận hành rạp Galaxy Quang Trung: lập lịch chiếu phim, cấu hình phòng và ghế, theo dõi doanh thu, tạo sự kiện khuyến mãi nhỏ. Anh dùng Dashboard của OMoTickBS thay cho Excel để quản lý lịch chiếu.

**Mục tiêu chính:**
- Lập lịch chiếu nhanh cho nhiều phòng trong tuần
- Cấu hình loại ghế và giá vé linh hoạt theo phòng
- Xem báo cáo đặt vé theo từng suất chiếu
- Tạo sự kiện / khuyến mãi tại rạp

**Điểm đau (Pain Points):**
- Phải điều phối lịch chiếu giữa nhiều phòng, dễ bị trùng giờ
- Giá vé thay đổi theo ngày / buổi (sáng rẻ hơn tối)
- Cần xem nhanh ghế nào còn trống trong suất chiếu sắp bắt đầu

**Hành vi kỹ thuật:**
- Chủ yếu dùng Desktop trong giờ hành chính
- Dashboard cần load nhanh, ít bước thao tác
- Không có kỹ năng kỹ thuật cao

**Kỳ vọng hệ thống:**
- Giao diện lập lịch dạng lịch (calendar view)
- Cảnh báo trùng phòng chiếu khi tạo lịch
- Báo cáo doanh thu đơn giản, xuất được PDF/CSV

**Quyền hệ thống:** `CINEMA_MANAGER` — phạm vi 1 Cinema cụ thể

---

## P-04: Brand Admin (Quản lý Chuỗi)

**Tên đại diện:** Trần Giám Đốc, 42 tuổi, Giám Đốc Vận Hành Galaxy Cinema

**Mô tả:**
Ông Trần quản lý toàn bộ hệ thống 15 rạp Galaxy trên toàn quốc. Ông dùng Dashboard OMoTickBS để theo dõi tổng quan, phê duyệt việc mở rạp mới, kéo phim mới về catalog Galaxy, và phân bổ phim cho từng rạp. Ông không lập lịch chiếu chi tiết — đó là việc của từng Cinema Manager.

**Mục tiêu chính:**
- Theo dõi doanh thu và hiệu suất của toàn bộ chuỗi
- Kéo phim mới từ danh mục nền tảng về cho Galaxy
- Mở rạp chi nhánh mới và theo dõi quá trình duyệt KYB
- Quản lý tài khoản Cinema Manager
- Phê duyệt cấu hình giá vé chéo nhiều rạp (nếu có)

**Điểm đau (Pain Points):**
- Khó biết rạp nào đang hoạt động kém / tốt khi nhìn tổng thể
- Mỗi lần mở rạp mới phải làm giấy tờ phức tạp → muốn process online đơn giản hơn
- Không muốn phim sai phân loại tuổi xuất hiện ở các rạp dành cho gia đình

**Hành vi kỹ thuật:**
- Dùng Desktop, giờ hành chính
- Cần báo cáo tổng hợp, drill-down đến từng rạp
- Yêu cầu audit trail rõ ràng cho compliance

**Kỳ vọng hệ thống:**
- Overview dashboard với KPIs: tổng vé bán, doanh thu, tỷ lệ lấp đầy ghế
- Workflow KYB minh bạch: biết hồ sơ đang ở bước nào
- Filter phim theo thể loại / đánh giá tuổi khi pull về catalog

**Quyền hệ thống:** `BRAND_ADMIN` — phạm vi toàn bộ Brand (tất cả Cinema thuộc Galaxy)

---

## P-05: Super Admin (Quản trị viên Nền tảng)

**Tên đại diện:** Đức Thạch, 30 tuổi, Co-founder kiêm Platform Admin của OMoTickBS

**Mô tả:**
Đức Thạch vận hành nền tảng OMoTickBS. Anh duyệt hồ sơ KYB của các brand/cinema mới, đẩy thông tin phim mới lên hệ thống, xử lý tranh chấp, và đảm bảo toàn bộ nền tảng hoạt động ổn định. Anh là người duy nhất có quyền thay đổi cấu hình hệ thống cấp cao.

**Mục tiêu chính:**
- Duyệt hồ sơ KYB nhanh chóng, có đủ thông tin để ra quyết định
- Đẩy phim mới lên catalog với đầy đủ metadata chính xác
- Giám sát sức khỏe hệ thống: số lượng booking, payment error rate, audit log
- Quản lý người dùng, khóa/mở khóa tài khoản khi cần
- Cấu hình thông số hệ thống (seat hold TTL, loyalty rate, payment config)

**Điểm đau (Pain Points):**
- Khối lượng hồ sơ KYB tăng nhanh khi nền tảng scale
- Cần xác minh tài liệu pháp lý mà không cần hỏi lại Brand
- Phát hiện sớm gian lận thanh toán hoặc booking bất thường

**Hành vi kỹ thuật:**
- Chỉ dùng Desktop (Admin Dashboard nội bộ)
- Yêu cầu security cao: 2FA, session timeout ngắn
- Cần quyền export dữ liệu và xem full audit log

**Kỳ vọng hệ thống:**
- KYB review queue với preview file tài liệu trực tiếp (Cloudinary viewer)
- Movie management tool với import bulk metadata
- Audit log searchable theo entity, actor, thời gian
- Alert khi có payment error spike

**Quyền hệ thống:** `SUPER_ADMIN` — phạm vi toàn bộ nền tảng (global scope)

---

## P-06: Đối Tác Mới (New Partner / Brand Applicant)

**Tên đại diện:** Hoàng Kiên, 38 tuổi, CEO chuỗi rạp địa phương tỉnh Bình Dương

**Mô tả:**
Hoàng Kiên sở hữu 3 rạp chiếu phim ở Bình Dương và muốn đưa hệ thống bán vé lên online thay vì bán tại quầy. Anh tìm hiểu về OMoTickBS qua giới thiệu, vào website, tự đăng ký tài khoản và gửi hồ sơ `Đăng ký Brand` bằng một form duy nhất sau khi đăng nhập. Anh không có đội kỹ thuật hỗ trợ nên cần luồng đơn giản, dễ hiểu. Sau khi được phê duyệt, anh trở thành Brand Admin và tiếp tục mở thêm chi nhánh.

**Mục tiêu chính:**
- Đăng ký thương hiệu trên OMoTickBS mà không cần qua đại diện bán hàng
- Biết chính xác hồ sơ của mình đang chờ duyệt hay cần bổ sung gì
- Gửi hồ sơ nhanh trong một lần thao tác
- Nhận phản hồi rõ ràng từ Super Admin nếu hồ sơ bị từ chối

**Điểm đau (Pain Points):**
- Không biết cần chuẩn bị giấy tờ gì, loại nào là bắt buộc
- Lo ngại về độ phức tạp của quy trình pháp lý
- Muốn biết tiến độ duyệt hồ sơ mà không phải gọi điện hỏi

**Hành vi kỹ thuật:**
- Dùng Desktop, thường làm ngoài giờ hành chính
- Kỹ năng kỹ thuật trung bình: dùng email, upload file được
- Chủ yếu thao tác gọn trong một lần gửi hồ sơ

**Kỳ vọng hệ thống:**
- Một form ngắn gọn, dễ hiểu, gom đủ 3 phần: thông tin brand, tài liệu minh chứng, điều khoản
- Hướng dẫn rõ tài liệu nào là bắt buộc và chấp nhận định dạng nào
- Trạng thái hồ sơ minh bạch: đang duyệt / cần bổ sung / đã duyệt
- Sau khi duyệt, tài khoản hiện tại tự động được nâng quyền (không cần tạo mới)

**Quyền hệ thống:** Ban đầu không có quyền đặc biệt (như P-02); sau khi UC-020 + UC-035 hoàn thành → được gán thêm scope `BRAND_ADMIN`.

---

---

## P-07: Nhân viên bán vé (Ticket Staff)

**Tên đại diện:** Mỹ Linh, 22 tuổi, nhân viên soát vé tại Galaxy Quang Trung

**Mô tả:**
Mỹ Linh làm việc tại quầy soát vé của rạp. Mỗi ngày cô xử lý hàng chục lượt khách check-in vé điện tử — quét QR Code, tra cứu booking ID khi khách không có QR, và in vé vật lý. Cô không có quyền chỉnh sửa lịch chiếu, xem báo cáo doanh thu, hay tạo tài khoản cho khách.

**Mục tiêu chính:**
- Xác nhận check-in nhanh, không gây hàng dài vào giờ cao điểm
- Tra cứu booking theo ID khi khách không có QR Code
- In lại vé vật lý khi máy in gặp sự cố mà không đổi trạng thái vé
- Nhận diện rõ ràng các trường hợp lỗi: vé đã dùng, sai rạp, suất đã qua

**Điểm đau (Pain Points):**
- Xử lý lượng khách lớn trước suất chiếu — mỗi giây đều quan trọng
- Khách hay quên email chứa vé, cần tra cứu thủ công
- Máy in nhiệt đôi khi hết giấy hoặc kẹt giấy; cần in lại mà không làm rối trạng thái booking

**Hành vi kỹ thuật:**
- Dùng màn hình cảm ứng hoặc máy tính tại quầy (không dùng điện thoại cá nhân)
- Chỉ dùng Staff App / Web — không có quyền vào Brand Dashboard hay Cinema Dashboard
- Cần giao diện tối giản, chữ lớn, phản hồi nhanh

**Kỳ vọng hệ thống:**
- Quét QR → hiển thị kết quả check-in trong vòng < 1 giây
- Màn hình kết quả phân biệt màu rõ ràng: xanh = hợp lệ, đỏ = lỗi kèm lý do cụ thể
- Nút "In lại" chỉ gửi lại lệnh in, không thay đổi `CHECKED_IN`
- Cảnh báo ngăn chặn gian lận: hiển thị tên nhân viên + giờ check-in nếu vé đã được dùng trước đó

**Quyền hệ thống:** `TICKET_STAFF` — phạm vi 1 Cinema cụ thể được gán (UC-029); được tạo và quản lý bởi Brand Admin hoặc Cinema Manager tùy `allow_staff_creation` config (UC-028)

---

## Tóm tắt Persona Map

| Persona | Loại tài khoản | Quyền hệ thống | Primary Surface | UC chính |
|---|---|---|---|---|
| P-01 Guest | Không có tài khoản | Không có | Customer Web | UC-001→006 |
| P-02 Member | Tài khoản người dùng | — | Customer Web | UC-001→008 |
| P-03 Cinema Manager | Staff account | `CINEMA_MANAGER` (1 cinema) | Cinema Dashboard | UC-011, 013, 014, 015 |
| P-04 Brand Admin | Staff account | `BRAND_ADMIN` (1 brand) | Brand Dashboard | UC-021→029 |
| P-05 Super Admin | Platform account | `SUPER_ADMIN` (global) | Admin Dashboard | UC-031→036 |
| P-06 New Partner | Tài khoản cơ bản (P-02) | — → `BRAND_ADMIN` sau khi duyệt | Customer Web → Brand Dashboard | UC-020, 035 |
| P-07 Ticket Staff | Staff account | `TICKET_STAFF` (1 cinema) | Staff App / Web | UC-016, 029 |
