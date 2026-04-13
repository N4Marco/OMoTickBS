# System Architecture — OMoTickBS

---

## 1. Kiểu kiến trúc (Architecture Pattern)

**Modular Monolith** — Một ứng dụng Spring Boot duy nhất, được tổ chức bên trong theo các **module độc lập** (auth, booking, payment, movie,...). Các module giao tiếp qua **internal service interfaces**, không qua HTTP.

**Lý do chọn Modular Monolith cho V1:**
- Đơn giản hóa deployment và observability so với microservices
- Dễ refactor/tách module thành microservice khi cần scale ở V2+
- Team nhỏ: tránh overhead vận hành của distributed system
- Transaction ACID vẫn đảm bảo trong V1 (booking + payment trong 1 DB)

---

## 2. Sơ đồ kiến trúc tổng quan

```
┌─────────────────────────────────────────────────────────────────┐
│                        CLIENTS                                  │
│  ┌──────────────────────┐   ┌──────────────────────────────┐    │
│  │  Customer Web App    │   │   Admin / Dashboard Web App  │    │
│  │  (Vite + React + TS) │   │   (Vite + React + TS)        │    │
│  └──────────┬───────────┘   └──────────────┬───────────────┘    │
└─────────────┼────────────────────────────────┼──────────────────┘
              │ HTTPS / REST                    │ HTTPS / REST
              ▼                                 ▼
┌─────────────────────────────────────────────────────────────────┐
│                    SPRING BOOT API SERVER                       │
│  ┌───────┐ ┌───────┐ ┌────────┐ ┌────────┐ ┌──────────────┐     │
│  │ Auth  │ │Booking│ │Payment │ │ Movie  │ │   Cinema     │     │
│  │Module │ │Module │ │Module  │ │Pipeline│ │   KYB Module │     │
│  └───────┘ └───┬───┘ └───┬────┘ └────────┘ └──────────────┘     │
│                │           │                                    │
│  ┌─────────────────────────────────────────────────────────┐    │
│  │                  Shared Layer                           │    │
│  │  Security (JWT) │ RBAC │ Exception Handler │ Utils      │    │
│  └─────────────────────────────────────────────────────────┘    │
└────────────────────────┬──────────────┬─────────────────────────┘
                         │              │
         ┌───────────────┼──────────────┼───────────────┐
         ▼               ▼              ▼               ▼
   ┌────────────┐  ┌──────────┐  ┌──────────────┐  ┌──────────┐
   │PostgreSQL  │  │  Redis   │  │  RabbitMQ    │  │Cloudinary│
   │(Primary DB)│  │(Cache +  │  │(Async Events)│  │(Media    │
   │            │  │Seat Hold │  │              │  │Storage)  │
   └────────────┘  │+ JWT     │  └──────┬───────┘  └──────────┘
                   │Blacklist)│         │
                   └──────────┘         ▼
                                ┌──────────────┐
                                │Notification  │
                                │Worker Service│
                                │(Resend +     │
                                │Firebase Push)│
                                └──────────────┘

                    ┌─────────────────────────────────────┐
                    │         EXTERNAL PAYMENT GATEWAYS   │
                    │  ┌─────────┐ ┌──────┐ ┌──────────┐  │
                    │  │ VNPay   │ │ MoMo │ │ ZaloPay  │  │
                    │  └─────────┘ └──────┘ └──────────┘  │
                    └─────────────────────────────────────┘
```

---

## 3. Tech Stack đầy đủ

| Layer | Technology | Version | Ghi chú |
|---|---|---|---|
| **Frontend** | Vite + React + TypeScript | React 19, TS 6.x | SPA, CSR |
| **State Management** | Zustand | latest | Global UI state |
| **Server State** | TanStack Query (React Query) | v5 | API cache, refetch |
| **UI Library** | Ant Design | v6 | Component library |
| **Styling** | Tailwind CSS | v4 | Utility-first |
| **Form Validation** | Zod + React Hook Form | latest | Schema-driven |
| **Backend** | Spring Boot | 4.x (Java 21) | Modular Monolith |
| **ORM** | Spring Data JPA + Hibernate | — | |
| **DB Migration** | Flyway | latest | Version-controlled SQL |
| **Primary DB** | PostgreSQL | 16 | Main data store |
| **Cache / Session** | Redis | 7 | Seat hold TTL, JWT blacklist |
| **Message Queue** | RabbitMQ | 3.x | Async booking confirm, email queue |
| **Media Storage** | Cloudinary | SDK v2 | KYB documents, movie posters |
| **Email Service** | Resend | latest | Transactional email, ticket QR |
| **Push Notification** | Firebase Cloud Messaging | v11 | Member push notifications |
| **Payment — VNPay** | VNPay SDK | v2 | Primary gateway |
| **Payment — MoMo** | MoMo API | v3 | |
| **Payment — ZaloPay** | ZaloPay API | v2 | |
| **Authentication** | JWT (jjwt) | 0.12.x | Stateless, HS256 (HMAC-SHA256) |
| **API Docs** | SpringDoc OpenAPI | v3 | Swagger UI tự động |
| **Containerization** | Docker + Docker Compose | — | Dev + Prod |
| **CI/CD** | GitHub Actions | — | |

---

## 4. Kiến trúc bảo mật (Security Architecture)

### 4.1 Authentication Flow

```
Client                    API Server                    Redis
  │                           │                            │
  │── POST /auth/login ──────►│                            │
  │                           │ Verify password hash       │
  │                           │ Generate: access_token (15min, HS256)
  │                           │           refresh_token (7 days)
  │◄── {access_token, ────────│                            │
  │     refresh_token}        │                            │
  │                           │                            │
  │── GET /api/v1/... ───────►│                            │
  │   Header: Bearer <token>  │ Verify JWT signature       │
  │                           │ Check Redis blacklist ────►│
  │                           │◄── not found (valid) ──────│
  │                           │ Extract claims (user, role, scope)
  │◄── 200 OK ────────────────│                            │
  │                           │                            │
  │── POST /auth/logout ─────►│                            │
  │                           │ Add token to blacklist ───►│
  │◄── 200 OK ────────────────│◄──────────────────────────│
```

### 4.2 RBAC Enforcement

Mọi API endpoint được annotate với `@RequiresPermission`:

```java
// Ví dụ:
@GetMapping("/api/v1/cinemas/{cinemaId}/screenings")
@RequiresPermission(role = "CINEMA_MANAGER", scopeType = "CINEMA")
public ResponseEntity<...> getScreenings(...) { }
```

Spring Security interceptor kiểm tra:
1. JWT hợp lệ và chưa bị blacklist
2. User có `role_id` phù hợp trong `user_role_scopes`
3. `cinema_id` trong token scope khớp với `{cinemaId}` trong path

### 4.3 API Security Headers

```
Strict-Transport-Security: max-age=31536000
X-Content-Type-Options: nosniff
X-Frame-Options: DENY
Content-Security-Policy: default-src 'self'
CORS: Whitelist chỉ các frontend domain (không dùng *)
```

### 4.4 Payment Security

- Tất cả webhook từ payment gateway phải xác minh **HMAC signature** trước khi xử lý
- Idempotency key trên mỗi payment_transaction để tránh ghi nhận trùng từ duplicate webhook
- Không lưu thông tin thẻ ngân hàng — chỉ lưu transaction ID từ gateway

---

## 5. Chiến lược Cache (Redis)

| Key Pattern | TTL | Mục đích |
|---|---|---|
| `seat:hold:{screeningId}:{seatId}` | 15 phút | Seat hold lock khi user đang chọn ghế |
| `jwt:blacklist:{jti}` | = thời gian còn lại của token | Logout / token invalidation |
| `movie:catalog:page:{page}:{filters}` | 5 phút | Cache kết quả tìm kiếm phim |
| `screening:seats:{screeningId}` | 30 giây | Cache trạng thái ghế cho seat map |

---

## 6. RabbitMQ Message Flows

| Exchange | Queue | Publisher | Consumer | Mục đích |
|---|---|---|---|---|
| `booking.exchange` | `booking.confirm` | BookingService (sau webhook) | TicketWorker | Generate + gửi QR email |
| `booking.exchange` | `booking.release` | Scheduler (seat hold timeout) | BookingWorker | Release expired seat holds |
| `kyb.exchange` | `kyb.notification` | KYBService (sau approve/reject) | NotificationWorker | Gửi email kết quả KYB |

---

## 7. Infrastructure — Docker Compose (Dev)

```yaml
# Tóm tắt services trong docker-compose.dev.yml
services:
  postgres:    PostgreSQL 16 — port 5432
  redis:       Redis 7 — port 6379
  rabbitmq:    RabbitMQ 3 + Management UI — port 5672, 15672
  api:         Spring Boot (./mvnw spring-boot:run) — port 8080
  client:      Vite React (pnpm dev) — port 5173
```

Chi tiết: xem [environment-setup.md](../05-development/environment-setup.md)

---

## 8. Deployment Architecture (Production)

```
Internet
    │
    ▼
[CDN / Load Balancer]
    │
    ├──► [Frontend Containers] (Nginx serving static Vite build)
    │
    └──► [API Containers] (Spring Boot JAR)
              │
              ├──► [PostgreSQL — Managed DB (RDS / Supabase)]
              ├──► [Redis — Managed Cache (ElastiCache / Upstash)]
              └──► [RabbitMQ — Managed (CloudAMQP)]
```

- Frontend: build thành static file → serve qua Nginx container
- Backend: Docker image từ Dockerfile → deploy qua CI/CD pipeline
- Database: Managed service (không tự host DB trong production)
- Secrets: Không hardcode, inject qua environment variables từ secret manager

---

## 9. Giám sát và Logging (Observability)

| Loại | Tool | Scope |
|---|---|---|
| Application logs | Spring Boot (Logback → stdout) | Structured JSON logs |
| Audit trail | `cinema_status_action_logs` table | KYB, cinema status changes |
| Payment logs | `payment_events` table | Webhook events per transaction |
| Health check | Spring Actuator `/actuator/health` | CI/CD deployment gate |
| Error tracking | V2 (Sentry hoặc tương đương) | Ngoài phạm vi V1 |
