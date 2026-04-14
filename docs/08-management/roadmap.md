# Roadmap — OMoTickBS

> Kế hoạch phát triển theo 3 phases. V1 là MVP production-ready.

---

## V1 — MVP (Core Booking Platform)

**Mục tiêu:** Hệ thống đặt vé hoạt động đầy đủ từ KYB đến QR vé.  
**Đối tượng:** 1–5 cinema brands, ≤ 50 cinemas, ≤ 500 users/ngày.

### V1 Features

| Feature | Actor | Priority |
|---|---|---|
| Đăng ký / Đăng nhập (JWT + Redis blacklist) | All | P0 |
| Brand self-service onboarding & KYB review (UC-020, UC-035) | Partner (P-06) + Super Admin | P0 |
| Cinema branch KYB registration & approval (UC-023, UC-032) | Brand Admin + Super Admin | P0 |
| Cinema, Room, Seat Type, Seat management | Cinema Manager + Brand Admin | P0 |
| Movie catalog (Admin) + Distribution pipeline | Super Admin + Brand Admin + Cinema Manager | P0 |
| Screening schedule (with overlap detection) | Cinema Manager | P0 |
| Seat map display (real-time held/booked status) | Guest + Member | P0 |
| Guest booking (no auth required) | Guest | P0 |
| Member booking | Member | P0 |
| Payment: VNPay + MoMo + ZaloPay (sandbox then live) | Guest + Member | P0 |
| Booking confirmation email with QR ticket | Guest + Member | P0 |
| Loyalty points accrual (1pt/10k VNĐ) | Member | P1 |
| Loyalty points redemption (voucher 10k/100pts) | Member | P1 |
| Voucher apply at checkout | Member | P1 |
| Cinema Events (promotions, discounts) | Cinema Manager | P1 |
| RBAC enforcement (5 roles) | All | P0 |
| Swagger UI documentation | Dev | P1 |

### V1 Non-Goals (deferred)
- Booking cancellation / refund automation
- Seat map editor (drag-and-drop)
- In-app notifications panel
- Analytics dashboard
- Mobile native apps

### V1 Acceptance Criteria
- P0 features fully functional on Staging
- Cypress E2E guest booking flow pass
- 0 CRITICAL security vulnerabilities (OWASP scan clean)
- API response time p99 < 500ms under 100 concurrent users
- Test coverage ≥ 80%

---

## V2 — Growth Features

**Mục tiêu:** Tăng retention member, operational control, cancellation support.

### V2 Features (tentative)

| Feature | Actor | Rationale |
|---|---|---|
| Booking cancellation + auto-refund | Member + Cinema Manager | Top user request |
| Push notifications (FCM) — booking events | Member | Engagement |
| In-app notification history | Member | Retention |
| Loyalty tier system (Silver/Gold/Platinum) | Member | Gamification |
| Loyalty points expiry management UI | Member | Point health |
| Seat map visual editor (drag-and-drop) | Cinema Manager | Ops efficiency |
| Cinema performance analytics (occupancy rate) | Cinema Manager + Brand Admin | Data-driven ops |
| Brand-level promotional voucher campaigns | Brand Admin | Marketing |
| Multi-language support (EN/VI) | All | Market expansion |
| Combo tickets (movie + snack/F&B) | Member | Revenue uplift |

---

## V3 — Scale & Business Intelligence

**Mục tiêu:** Platform-level analytics, 3rd party integrations, self-service onboarding.

### V3 Features (tentative)

| Feature | Actor | Rationale |
|---|---|---|
| Admin analytics dashboard (revenue, heatmaps) | Super Admin | Business insight |
| Trusted brand fast-track (auto-approve or skip manual KYB review for pre-screened partners) | Super Admin + Brand Admin | Scale |
| Mobile apps (React Native) | Guest + Member | Mobile-first Vietnam |
| Reserved seat pre-sale (before general availability) | Member (premium tier) | Premium value |
| Partner API (3rd party ticketing integrations) | 3rd parties | Ecosystem |
| Seat recommendation engine (AI-based) | Member | Personalization |
| Dynamic pricing based on demand | Cinema Manager | Revenue management |

---

## Timeline Estimate (V1)

> Timeline chỉ mang tính chất tham khảo, phụ thuộc team size.

| Phase | Tasks | Duration |
|---|---|---|
| Phase 0: Setup | Repo, CI/CD, DB, Auth | 1 tuần |
| Phase 1: Brand Onboarding + Cinema Ops | Brand self-service onboarding (UC-020/UC-035), Cinema, KYB, Rooms, Seats | 2.5 tuần |
| Phase 2: Movie Pipeline | Movie catalog, Distribution, Screenings | 1.5 tuần |
| Phase 3: Booking Core | Seat hold, Guest/Member booking | 2 tuần |
| Phase 4: Payment | VNPay + MoMo + ZaloPay integration | 1.5 tuần |
| Phase 5: Loyalty | Points, Vouchers, Events | 1 tuần |
| Phase 6: Notifications | Resend email, QR generation | 0.5 tuần |
| Phase 7: Frontend | All UI pages + integration | 4 tuần (parallel) |
| Phase 8: QA & Launch | E2E tests, security scan, staging validation | 1 tuần |
| **Total** | | **~11–13 tuần** |
