# Task Breakdown — OMoTickBS V1

> Tất cả task cho V1. Format: `BE-{n}` (Backend) / `FE-{n}` (Frontend).  
> Priority: P0 = blocking, P1 = important, P2 = nice-to-have V1.

---

## Phase 0: Project Setup

| ID | Task | Type | Priority | Dependency |
|---|---|---|---|---|
| BE-001 | Khởi tạo Spring Boot project (Java 21, Maven) | BE | P0 | - |
| BE-002 | Cấu hình PostgreSQL + Flyway | BE | P0 | BE-001 |
| BE-003 | Cấu hình Redis + RedisTemplate | BE | P0 | BE-001 |
| BE-004 | Cấu hình RabbitMQ exchanges + queues | BE | P0 | BE-001 |
| BE-005 | Setup Cloudinary SDK | BE | P0 | BE-001 |
| BE-006 | Setup Resend email client | BE | P0 | BE-001 |
| BE-007 | Cấu hình SpringDoc OpenAPI (Swagger UI) | BE | P1 | BE-001 |
| BE-008 | Docker Compose dev (Postgres, Redis, RabbitMQ) | BE | P0 | - |
| BE-009 | GitHub Actions PR Gate pipeline | DevOps | P0 | - |
| BE-010 | GitHub Actions Deploy to Staging pipeline | DevOps | P1 | BE-009 |
| FE-001 | Khởi tạo Vite + React 18 + TypeScript project | FE | P0 | - |
| FE-002 | Setup Tailwind CSS + Ant Design v5 | FE | P0 | FE-001 |
| FE-003 | Setup TanStack Query v5 + Axios | FE | P0 | FE-001 |
| FE-004 | Setup Zustand stores structure | FE | P0 | FE-001 |
| FE-005 | Setup Zod + React Hook Form | FE | P1 | FE-001 |
| FE-006 | Setup Vitest + React Testing Library | FE | P1 | FE-001 |

---

## Phase 1: Auth & RBAC

| ID | Task | UC/BL Ref | Priority | Dependency |
|---|---|---|---|---|
| BE-011 | Flyway V1: RBAC tables (roles, permissions, user_roles) | - | P0 | BE-002 |
| BE-012 | Flyway V2: users table + user_role_scopes table + DataSeeder (CommandLineRunner, SETUP_ADMIN_EMAIL/PASSWORD) | - | P0 | BE-011 |
| BE-013 | Implement JWT HS256 (HMAC secret) + JwtUtil| - | P0 | BE-001 |
| BE-014 | JwtAuthFilter (request filter) | - | P0 | BE-013 |
| BE-015 | POST /auth/register — Member registration | UC-041 | P0 | BE-014 |
| BE-016 | POST /auth/login — Login + issue tokens | UC-042 | P0 | BE-014 |
| BE-017 | POST /auth/logout — Redis blacklist | - | P0 | BE-013 |
| BE-018 | POST /auth/refresh — Refresh token | - | P0 | BE-013 |
| BE-019 | RBAC @RequiresPermission annotation + AOP | - | P0 | BE-014 |
| BE-020 | GlobalExceptionHandler + ApiResponse wrapper | - | P0 | BE-001 |
| FE-011 | Login page + form validation | - | P0 | FE-005 |
| FE-012 | Register page + form validation | - | P0 | FE-005 |
| FE-013 | Auth store (Zustand) + axios interceptor (token attach + refresh) | - | P0 | FE-003, FE-004 |
| FE-014 | Protected route component | - | P0 | FE-013 |
| FE-015 | Role-based navigation rendering | - | P1 | FE-013 |

---

## Phase 2: Brand Onboarding + Cinema Management

### Brand Self-Service Onboarding (UC-020 + UC-035)

| ID | Task | UC/BL Ref | Priority | Dependency |
|---|---|---|---|---|
| BE-021 | Flyway V3: brands (status enum, owner_id, description) + brand_documents + cinemas | - | P0 | BE-012 |
| BE-022 | Brand Onboarding APIs: GET /brands/check-name · POST /brands/draft · POST /brands/{id}/documents · POST /brands/{id}/submit | UC-020 | P0 | BE-005, BE-021 |
| BE-023 | GET/PATCH /brands/{id} — Manage brand info | - | P0 | BE-022 |
| BE-024 | GET /admin/brands + GET /admin/brands/{id} — Brand review queue | UC-035 | P0 | BE-021 |
| BE-025 | PATCH /admin/brands/{id}/approve — Grant BRAND_ADMIN scope + INSERT user_role_scopes | UC-035 | P0 | BE-004, BE-024 |
| BE-026 | PATCH /admin/brands/{id}/reject — Reject + RabbitMQ notify | UC-035 | P0 | BE-004, BE-024 |

### Cinema Branch Management (UC-023 + UC-024 + UC-032)

| ID | Task | UC/BL Ref | Priority | Dependency |
|---|---|---|---|---|
| BE-027 | POST /brands/{id}/cinemas — Create cinema branch + branch KYB docs (multipart + Cloudinary) | UC-023 | P0 | BE-005, BE-022 |
| BE-028 | GET /brands/{id}/cinemas + GET /cinemas/{id} | - | P0 | BE-027 |
| BE-029 | GET /admin/kyb + PATCH /admin/kyb/{id}/approve + /reject — Cinema KYB review | UC-032 | P0 | BE-004, BE-027 |
| BE-030 | Brand + Cinema KYB Notification Consumers (RabbitMQ → Resend) | - | P0 | BE-006 |
| FE-021 | Brand Admin + Cinema Manager dashboard layout | - | P0 | FE-014 |
| FE-022 | Multi-step Brand Onboarding form (Steps 2–5, onBlur name check, draft recovery) | UC-020 | P0 | FE-005 |
| FE-023 | Brand onboarding status page + Super Admin brand review screen | UC-020, UC-035 | P0 | FE-014 |
| FE-024 | Cinema branch form + KYB upload + Super Admin cinema KYB review screen | UC-023, UC-032 | P0 | FE-014 |

---

## Phase 3: Movie Catalog & Distribution

| ID | Task | UC/BL Ref | Priority | Dependency |
|---|---|---|---|---|
| BE-031 | Flyway V4: movies + genres + movie_genres + brand_movies + cinema_movies | - | P0 | BE-021 |
| BE-032 | POST /admin/movies — Create movie (Admin) | UC-031 | P0 | BE-031 |
| BE-033 | PATCH /admin/movies/{id} — Update/publish/unpublish | - | P0 | BE-032 |
| BE-034 | POST /admin/movies/{id}/push-to-brands — Distribute to brands | BL-004 | P0 | BE-032 |
| BE-035 | POST /brands/{id}/movies/{id}/pull — Brand pulls movie | BL-004 | P0 | BE-034 |
| BE-036 | POST /cinemas/{id}/movies/{id}/assign — Cinema assigns movie | BL-004 | P0 | BE-035 |
| BE-037 | GET /movies — Public movie list (Redis cache 5min) | - | P0 | BE-003 |
| BE-038 | GET /movies/{id} — Movie detail | - | P0 | BE-031 |
| FE-031 | Movie catalog page (grid view, search, filter by genre) | - | P0 | FE-003 |
| FE-032 | Movie detail page | - | P0 | FE-031 |
| FE-033 | Admin movie management (create, edit, distribute) | UC-031 | P0 | FE-014 |
| FE-034 | Brand Admin movie library (pull movie, assign to cinema) | - | P0 | FE-014 |

---

## Phase 4: Rooms, Seat Types, Seats & Screenings

| ID | Task | UC/BL Ref | Priority | Dependency |
|---|---|---|---|---|
| BE-041 | Flyway V5: rooms + seat_types + seats | - | P0 | BE-021 |
| BE-042 | CRUD /cinemas/{id}/rooms | UC-012 | P0 | BE-041 |
| BE-043 | CRUD /cinemas/{id}/seat-types | UC-012 | P0 | BE-041 |
| BE-044 | POST /rooms/{id}/seats/bulk — Bulk create seats | UC-012 | P0 | BE-043 |
| BE-045 | Flyway V6: screenings + screening_seat_status | - | P0 | BE-031, BE-041 |
| BE-046 | POST /screenings — Create screening (overlap detection) | BL-004, EC-010 | P0 | BE-045 |
| BE-047 | GET /movies/{id}/screenings — List screenings by movie | UC-001 | P0 | BE-046 |
| BE-048 | GET /screenings/{id}/seat-map — Seat map with Redis overlay | BL-001 | P0 | BE-003 |
| FE-041 | Cinema Manager: Room + Seat Type management UI | UC-012 | P0 | FE-024 |
| FE-042 | Cinema Manager: Screening calendar + create screening form | UC-011 | P0 | FE-041 |
| FE-043 | Public: Screening picker (date/time selector) | UC-001 | P0 | FE-032 |
| FE-044 | Seat map component (real-time status, selection, max 8) | UC-001, BL-001 | P0 | FE-043 |

---

## Phase 5: Booking Core

| ID | Task | UC/BL Ref | Priority | Dependency |
|---|---|---|---|---|
| BE-051 | Flyway V7: bookings + booking_items | - | P0 | BE-045 |
| BE-052 | SeatHoldService (Redis SETNX atomic, rollback) | BL-001, EC-001 | P0 | BE-003 |
| BE-053 | POST /bookings — Create booking (guest + member) | UC-001, UC-003 | P0 | BE-052 |
| BE-054 | GET /bookings/{id} — Booking detail | - | P0 | BE-053 |
| BE-055 | GET /users/me/bookings — User booking history | UC-007 | P0 | BE-053 |
| BE-056 | BookingExpiryScheduler (@Scheduled) | EC-003 | P0 | BE-053 |
| BE-057 | SeatReleaseConsumer (RabbitMQ) | BL-001 | P0 | BE-004 |
| FE-051 | Booking summary page (selected seats, pricing) | - | P0 | FE-044 |
| FE-052 | Guest checkout form (email + phone validation) | BL-008 | P0 | FE-005 |
| FE-053 | Booking countdown timer (15min expiry) | BL-001 | P0 | FE-051 |
| FE-054 | Booking history page (member) | UC-044 | P1 | FE-014 |

---

## Phase 6: Payment

| ID | Task | UC/BL Ref | Priority | Dependency |
|---|---|---|---|---|
| BE-061 | Flyway V8: payment_transactions + payment_events | - | P0 | BE-051 |
| BE-062 | POST /payments/initiate — Create payment URL (VNPay/MoMo/ZaloPay) | - | P0 | BE-061 |
| BE-063 | GET /payments/{bookingId}/status — Payment status | - | P0 | BE-062 |
| BE-064 | POST /payments/webhook/vnpay — VNPay webhook + HMAC verify | BL-010, EC-002 | P0 | BE-062 |
| BE-065 | POST /payments/webhook/momo — MoMo webhook + HMAC verify | BL-010 | P0 | BE-062 |
| BE-066 | POST /payments/webhook/zalopay — ZaloPay webhook + HMAC verify | BL-010 | P0 | BE-062 |
| BE-067 | BookingConfirmConsumer — confirm booking + update seat status + send email + accrue loyalty | - | P0 | BE-004, BE-006 |
| FE-061 | Payment method selector (VNPay / MoMo / ZaloPay) | - | P0 | FE-053 |
| FE-062 | Payment redirect flow (initiate → redirect → return) | - | P0 | FE-061 |
| FE-063 | Payment success/failure page | - | P0 | FE-062 |

---

## Phase 7: Loyalty & Events

| ID | Task | UC/BL Ref | Priority | Dependency |
|---|---|---|---|---|
| BE-071 | Flyway V9: loyalty_accounts + loyalty_transactions + vouchers | - | P1 | BE-061 |
| BE-072 | LoyaltyService.accruePoints() (post CONFIRMED) | BL-007 | P1 | BE-071 |
| BE-073 | POST /loyalty/redeem — Redeem points for voucher | BL-007 | P1 | BE-072 |
| BE-074 | GET /loyalty/balance — Points balance + transaction history | - | P1 | BE-072 |
| BE-075 | Voucher validation + lock/unlock in BookingService | BL-006, EC-008 | P1 | BE-071 |
| BE-076 | Flyway V10: cinema_events | - | P1 | BE-045 |
| BE-077 | CRUD /events — Cinema event management | UC-014 | P1 | BE-076 |
| BE-078 | Pricing formula: event discount + voucher stacking | BL-005, BL-006 | P1 | BE-077 |
| FE-071 | Loyalty widget (balance, earn/spend history) | - | P1 | FE-054 |
| FE-072 | Voucher apply at checkout | BL-006 | P1 | FE-052 |
| FE-073 | Points redemption page | - | P1 | FE-071 |
| FE-074 | Cinema Manager: Events management UI | UC-014 | P1 | FE-042 |

---

## Phase 8: QA & Launch Prep

| ID | Task | Priority | Owner |
|---|---|---|---|
| QA-001 | Write + run Cypress E2E: Full guest booking flow | P0 | QA |
| QA-002 | Write + run Cypress E2E: Member booking + voucher | P0 | QA |
| QA-003 | Write + run Cypress E2E: Brand self-service onboarding (UC-020) + brand approval (UC-035) | P0 | QA |
| QA-004 | OWASP ZAP security scan on Staging | P0 | Dev |
| QA-005 | JWT tampering + RBAC matrix test | P0 | Dev |
| QA-006 | Load test: 100 concurrent bookings (k6 basic) | P1 | Dev |
| QA-007 | Payment sandbox end-to-end (VNPay + MoMo + ZaloPay) | P0 | Dev |
| QA-008 | Manual QA sign-off — all P0 features | P0 | Lead |
| QA-009 | Setup GitHub Production environment with manual approval | P0 | DevOps |
| QA-010 | Production keys rotation + secret injection | P0 | DevOps |

---

## Dependency Graph Summary

```
Phase 0 (Setup)
    ↓
Phase 1 (Auth)
    ↓
Phase 2 (Brand Onboarding + Cinema)  ← parallel với Phase 1 (FE side)
    ↓
Phase 3 (Movies)
    ↓
Phase 4 (Rooms/Screenings)
    ↓
Phase 5 (Booking)
    ↓
Phase 6 (Payment)              ← Phase 5 phải xong trước
    ↓
Phase 7 (Loyalty/Events)       ← Không block Phase 6
    ↓
Phase 8 (QA/Launch)
```

**Frontend** chạy song song từ Phase 1 trở đi — cần Backend APIs ổn định (hoặc dùng MSW mock).
