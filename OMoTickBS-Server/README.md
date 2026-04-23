# OMoTickBS-Server

## 🚀 Hướng dẫn chạy dự án backend (Spring Boot)

### 1. Yêu cầu môi trường
- IntelliJ IDE có sẵn Java SDK 21, language chọn bản 21 temurin
- Docker Desktop App
- Để trống khoảng 10GB cho cả dự án + docker

### 2. Các bước setup nhanh
1. **Clone source:**
	```bash
	git clone https://github.com/your-org/OMoTickBS.git
	cd OMoTickBS/OMoTickBS-Server
	```
2. **Copy file cấu hình mẫu:**
	```bash
	cp .env.example .env
	# Hoặc tự tạo file .env theo mẫu, chỉnh DB, port nếu cần
	```
3. **Khởi động database, redis, rabbitmq bằng docker-compose (khuyên dùng):**
	```bash
	docker-compose -f ../docker-compose.dev.yml up -d
	```
4. **Chạy server:**
	```bash
	./mvnw spring-boot:run
	# Hoặc dùng IDE
	```
5. **Kiểm tra log:**
    - Nếu thấy dòng `🚀 ĐANG ÉP FLYWAY KHỞI ĐỘNG BẰNG TAY...` là đã migrate database vào db thành công.
	- Nếu thấy dòng `CHẠY DATA SEEDER CHO PROFILE DEV` là đã seed tài khoản test thành công.
	- API docs: http://localhost:8080/api/v1/swagger-ui.html

### 3. Thông tin tài khoản test
Khi chạy backend với profile `dev`, hệ thống sẽ tự động seed các tài khoản test sau vào database:

| Email                        | Mật khẩu    | Vai trò (Role)         | Ghi chú                                  |
|------------------------------|-------------|------------------------|------------------------------------------|
| superadmin@dev.local         | change-me   | SUPER_ADMIN            | Quản trị hệ thống                        |
| brandlotte@dev.local         | change-me   | BRAND_ADMIN            | Chủ thương hiệu Lotte Cinema             |
| brandstarlight@dev.local     | change-me   | BRAND_ADMIN            | Chủ thương hiệu Starlight                |
| managerlotte@dev.local       | change-me   | CINEMA_MANAGER         | Quản lý rạp chính Lotte Hà Nội           |
| managerlottebranch@dev.local | change-me   | CINEMA_MANAGER         | Quản lý rạp chi nhánh Lotte Hải Phòng    |
| managerstarlight@dev.local   | change-me   | CINEMA_MANAGER         | Quản lý rạp chính Starlight HCM          |
| managerstarlightbranch@dev.local | change-me | CINEMA_MANAGER        | Quản lý rạp chi nhánh Starlight Cần Thơ  |
| stafflotte@dev.local         | change-me   | TICKET_STAFF           | Nhân viên bán vé Lotte Hà Nội            |
| stafflottebranch@dev.local   | change-me   | TICKET_STAFF           | Nhân viên bán vé Lotte Hải Phòng         |
| staffstarlight@dev.local     | change-me   | TICKET_STAFF           | Nhân viên bán vé Starlight HCM           |
| staffstarlightbranch@dev.local | change-me | TICKET_STAFF           | Nhân viên bán vé Starlight Cần Thơ       |
| member1@dev.local            | change-me   | MEMBER                 | Khách hàng thông thường                  |
| member2@dev.local            | change-me   | MEMBER                 | Khách hàng thông thường                  |