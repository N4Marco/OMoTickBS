# Environments — OMoTickBS

> Ba môi trường triển khai: Development → Staging → Production.

---

## 1. Tổng quan

| Thuộc tính | Development (Local) | Staging | Production |
|---|---|---|---|
| Mục đích | Developer local work | QA testing, pre-release validation | Live system phục vụ user thật |
| URL Frontend | http://localhost:5173 | https://staging.omotickbs.vn | https://omotickbs.vn |
| URL Backend | http://localhost:8080 | https://api.staging.omotickbs.vn | https://api.omotickbs.vn |
| Deploy trigger | Manual (`mvn spring-boot:run`) | Auto – push to `develop` | Manual approval sau PR `develop → main` |
| Database | PostgreSQL local (Docker) | PostgreSQL Staging | PostgreSQL Production (managed) |
| Dữ liệu | Seed data (dev fixtures) | Seeded test data | Real data |
| Payment APIs | Sandbox | Sandbox | Live (production keys) |
| Monitoring | Logs only | Basic alerts | Full Observability |

---

## 2. Environment Variables Matrix

| Variable | Development | Staging | Production |
|---|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `dev` | `staging` | `prod` |
| `SETUP_ADMIN_EMAIL` | Email admin cần tạo | — (admin đã có) | — (admin đã có) |
| `SETUP_ADMIN_PASSWORD` | Password admin (min 8 ký tự) | — | — |
| `DB_HOST` | `localhost` | Staging DB host | Prod DB host (RDS/Cloud) |
| `DB_NAME` | `omotickbs` | `omotickbs_staging` | `omotickbs_prod` |
| `VNPAY_URL` | Sandbox URL | Sandbox URL | **Live URL** |
| `VNPAY_TMN_CODE` | Sandbox code | Sandbox code | **Live code** |
| `MOMO_ENDPOINT` | Sandbox | Sandbox | **Live** |
| `ZALOPAY_ENDPOINT` | Sandbox | Sandbox | **Live** |
| `RESEND_FROM_EMAIL` | `dev@omotickbs.vn` | `staging@omotickbs.vn` | `tickets@omotickbs.vn` |
| `CLOUDINARY_CLOUD_NAME` | Dev cloud | Staging cloud | **Prod cloud** |
| `JWT_EXPIRATION_MS` | `86400000` (24h) | `86400000` | `3600000` (1h tighter) |
| `LOG_LEVEL` | `DEBUG` | `INFO` | `WARN` |

---

## 3. Development Environment

**Infrastructure:** Docker Compose local  
**File:** `docker-compose.dev.yml`

```yaml
services:
  postgres:
    image: postgres:16
    environment:
      POSTGRES_DB: omotickbs
      POSTGRES_USER: omotickbs_user
      POSTGRES_PASSWORD: changeme_local
    ports:
      - "5432:5432"
    volumes:
      - postgres_data:/var/lib/postgresql/data

  redis:
    image: redis:7-alpine
    ports:
      - "6379:6379"

  rabbitmq:
    image: rabbitmq:3-management
    ports:
      - "5672:5672"
      - "15672:15672"
    environment:
      RABBITMQ_DEFAULT_USER: guest
      RABBITMQ_DEFAULT_PASS: guest
```

**Không bao gồm** application server trong Docker (chạy riêng qua IDE hoặc `mvn spring-boot:run`).

---

## 4. Staging Environment

**Mục đích:** QA manual testing + Cypress E2E + Pre-release validation

**Infrastructure:**
- Cloud VPS hoặc Docker Swarm (single node đủ cho V1)
- Shared PostgreSQL database (non-production data)
- Redis single instance
- RabbitMQ single node

**Deployment:** GitHub Actions tự động deploy khi push vào `develop`  
**Monitoring:** Basic error alerting qua Resend email khi exception rate tăng

**Seed data cho Staging:**
- 5 cinema brands (1 VERIFIED, 1 PENDING, 1 REJECTED)
- 10 cinemas với đầy đủ rooms và seats
- 20 movies (10 PUBLISHED, 5 COMING_SOON, 5 UNPUBLISHED)
- 50 screenings trong 7 ngày tới
- 5 test user accounts (khác nhau roles)

---

## 5. Production Environment

**Mục đích:** Live system

**Infrastructure Requirements (V1):**
| Component | Specification |
|---|---|
| Backend | 2 vCPU, 4GB RAM (có thể scale horizontally) |
| Frontend | Static files trên CDN (Cloudflare/Vercel) |
| PostgreSQL | 2 vCPU, 8GB RAM, 100GB SSD, daily backup |
| Redis | 1GB RAM, persistence enabled (RDB + AOF) |
| RabbitMQ | 2 vCPU, 2GB RAM, durable queues |

**Backup Strategy:**
- PostgreSQL: daily snapshot, 30-day retention, point-in-time recovery
- Redis: RDB snapshot mỗi 1h, AOF cho transactional durability
- Cloudinary: files persist permanently (no TTL on KYB docs)

**SSL/TLS:**
- Tất cả traffic HTTPS (TLS 1.2+)
- Cloudflare hoặc Let's Encrypt certificates

---

## 6. Secrets Management

| Environment | Phương pháp |
|---|---|
| Development | `.env` file (không commit, trong `.gitignore`) |
| Staging | GitHub Actions Secrets, inject vào Docker containers |
| Production | GitHub Actions Secrets (production env group) với manual approval |

**Không bao giờ:**
- Commit secrets vào Git
- Log secrets trong application logs
- Hardcode keys trong `application.yml`

---

## 7. Data Isolation

| Rule | Áp dụng |
|---|---|
| Production data không dùng cho dev/staging | Tuyệt đối |
| Staging DB có thể reset lại từ seed | Cho phép |
| Production DB không bao giờ reset/truncate | Tuyệt đối cấm |
| Staging payment = Sandbox keys only | Bắt buộc |
| Test accounts không có trong Production | Bắt buộc |
