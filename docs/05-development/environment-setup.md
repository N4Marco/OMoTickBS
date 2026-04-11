# Environment Setup — OMoTickBS

> Hướng dẫn cài đặt môi trường development local từ đầu.

---

## 1. Prerequisites

| Tool | Phiên bản tối thiểu | Kiểm tra |
|---|---|---|
| Java JDK | 21 (LTS) | `java -version` |
| Maven | 3.9+ | `mvn -version` |
| Node.js | 20 LTS | `node -v` |
| pnpm | 9+ | `pnpm -v` |
| Docker Desktop | Latest | `docker -v` |
| Docker Compose | v2+ (bundled) | `docker compose version` |
| Git | 2.40+ | `git -v` |

---

## 2. Clone và cấu hình

```bash
git clone https://github.com/your-org/OMoTickBS.git
cd OMoTickBS
```

---

## 3. Biến môi trường (Environment Variables)

### 3.1 Backend `.env`

Tạo file `OMoTickBS-Server/.env` từ template:

```bash
cp OMoTickBS-Server/.env.example OMoTickBS-Server/.env
```

Nội dung `.env.example`:

```dotenv
# ─── Application ───────────────────────────────────────
SPRING_PROFILES_ACTIVE=dev
SERVER_PORT=8080

# ─── Database ──────────────────────────────────────────
DB_HOST=localhost
DB_PORT=5432
DB_NAME=omotickbs
DB_USERNAME=omotickbs_user
DB_PASSWORD=changeme_local

# ─── Redis ─────────────────────────────────────────────
REDIS_HOST=localhost
REDIS_PORT=6379
REDIS_PASSWORD=

# ─── RabbitMQ ──────────────────────────────────────────
RABBITMQ_HOST=localhost
RABBITMQ_PORT=5672
RABBITMQ_USERNAME=guest
RABBITMQ_PASSWORD=guest

# ─── JWT (RS256) ───────────────────────────────────────
# Đặt private key trong resources/keys/private.pem
# Public key trong resources/keys/public.pem
JWT_EXPIRATION_MS=86400000
JWT_REFRESH_EXPIRATION_MS=2592000000

# ─── Cloudinary ────────────────────────────────────────
CLOUDINARY_CLOUD_NAME=your_cloud_name
CLOUDINARY_API_KEY=your_api_key
CLOUDINARY_API_SECRET=your_api_secret

# ─── Resend (Email) ────────────────────────────────────
RESEND_API_KEY=re_xxxxxxxxxxxx
RESEND_FROM_EMAIL=tickets@omotickbs.vn

# ─── Firebase FCM ──────────────────────────────────────
# Đặt service account JSON tại resources/firebase-service-account.json
FIREBASE_PROJECT_ID=your_firebase_project_id

# ─── VNPay ─────────────────────────────────────────────
VNPAY_URL=https://sandbox.vnpayment.vn/paymentv2/vpcpay.html
VNPAY_TMN_CODE=your_tmn_code
VNPAY_HASH_SECRET=your_hash_secret
VNPAY_RETURN_URL=http://localhost:5173/payment/return

# ─── MoMo ──────────────────────────────────────────────
MOMO_ENDPOINT=https://test-payment.momo.vn/v3/gateway/api/create
MOMO_PARTNER_CODE=your_partner_code
MOMO_ACCESS_KEY=your_access_key
MOMO_SECRET_KEY=your_secret_key
MOMO_RETURN_URL=http://localhost:5173/payment/return
MOMO_NOTIFY_URL=http://your-ngrok-url/api/v1/payments/webhook/momo

# ─── ZaloPay ───────────────────────────────────────────
ZALOPAY_ENDPOINT=https://sb-openapi.zalopay.vn/v2/create
ZALOPAY_APP_ID=your_app_id
ZALOPAY_KEY1=your_key1
ZALOPAY_KEY2=your_key2
ZALOPAY_CALLBACK_URL=http://your-ngrok-url/api/v1/payments/webhook/zalopay
```

> **Lưu ý:** Để test payment webhooks locally, cần dùng [ngrok](https://ngrok.com/) để expose localhost:
> ```bash
> ngrok http 8080
> # Sao chép URL ngrok vào MOMO_NOTIFY_URL, ZALOPAY_CALLBACK_URL, VNPAY_RETURN_URL
> ```

### 3.2 Frontend `.env`

Tạo file `OMoTickBS-Client/.env.local`:

```dotenv
VITE_API_BASE_URL=http://localhost:8080/api/v1
VITE_APP_NAME=OMoTickBS
VITE_VNPAY_RETURN_URL=http://localhost:5173/payment/return
```

---

## 4. Khởi động với Docker Compose (Development)

```bash
# Chạy infrastructure services (PostgreSQL, Redis, RabbitMQ)
docker compose -f docker-compose.dev.yml up -d

# Kiểm tra status
docker compose -f docker-compose.dev.yml ps
```

**Services khởi động:**

| Service | Port | UI |
|---|---|---|
| PostgreSQL 16 | 5432 | - |
| Redis 7 | 6379 | `redis-cli` |
| RabbitMQ 3 | 5672 (AMQP), 15672 (UI) | http://localhost:15672 (guest/guest) |

---

## 5. Khởi động Backend

```bash
cd OMoTickBS-Server

# Load .env và chạy
mvn spring-boot:run -Dspring-boot.run.profiles=dev

# Hoặc dùng IDE (IntelliJ IDEA):
# Run Configuration → Active Profile: dev → Set .env file path
```

**Xác nhận hoạt động:**
- Swagger UI: http://localhost:8080/swagger-ui/index.html
- Health check: http://localhost:8080/actuator/health

---

## 6. Khởi động Frontend

```bash
cd OMoTickBS-Client
pnpm install
pnpm dev
```

**App URL:** http://localhost:5173

---

## 7. Database Schema Setup

Flyway tự động chạy migrations khi Spring Boot khởi động:

```
[Flyway] Successfully applied 7 migrations to schema "public"
```

**Kiểm tra database:**
```bash
# Kết nối psql
docker exec -it omotickbs-postgres psql -U omotickbs_user -d omotickbs

# Xem tables
\dt
```

---

## 8. Generate JWT RS256 Keys

```bash
# Tạo private key
openssl genrsa -out OMoTickBS-Server/src/main/resources/keys/private.pem 2048

# Tạo public key từ private key
openssl rsa -in OMoTickBS-Server/src/main/resources/keys/private.pem \
  -pubout -out OMoTickBS-Server/src/main/resources/keys/public.pem
```

> **Không commit** file `private.pem` lên Git. File đã được thêm vào `.gitignore`.

---

## 9. IDE Setup (IntelliJ IDEA recommended)

1. **Import Project:** File → Open → Chọn `OMoTickBS-Server/pom.xml`
2. **Java SDK:** File → Project Structure → SDK → Java 21
3. **Lombok:** Install Lombok plugin → Enable annotation processing
4. **EnvFile Plugin:** Install `.env` file support plugin → Link `OMoTickBS-Server/.env`
5. **Code Style:** Import `codestyle-intellij.xml` từ `.github/` folder (nếu có)

---

## 10. Kiểm tra toàn bộ stack

```bash
# 1. Docker services OK?
docker compose -f docker-compose.dev.yml ps
# Tất cả status: Up

# 2. Backend OK?
curl http://localhost:8080/actuator/health
# {"status":"UP"}

# 3. Frontend OK?
# Mở http://localhost:5173 trên trình duyệt

# 4. Swagger UI OK?
# Mở http://localhost:8080/swagger-ui/index.html

# 5. RabbitMQ UI OK?
# Mở http://localhost:15672 (guest/guest)
```

---

## 11. Troubleshooting

| Vấn đề | Nguyên nhân | Giải pháp |
|---|---|---|
| Port 5432 already in use | PostgreSQL local đang chạy | `sudo service postgresql stop` hoặc đổi port trong docker-compose |
| Flyway migration failed | Schema conflict hoặc duplicate version | `mvn flyway:repair` và kiểm tra migration history |
| Redis connection refused | Docker chưa khởi động | `docker compose up -d redis` |
| JWT invalid token | Keys không sync | Xóa token trong browser, login lại |
| CORS error on frontend | Backend URL sai hoặc CORS config | Kiểm tra `VITE_API_BASE_URL` và `WebConfig.java` |
