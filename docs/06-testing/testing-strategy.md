# Testing Strategy — OMoTickBS

> Chiến lược kiểm thử toàn diện theo Test Pyramid: Unit → Integration → E2E.  
> Target overall coverage: **≥ 80%** (line coverage, critical paths).

---

## 1. Test Pyramid

```
              ┌─────────────┐
              │    E2E      │  10% — Cypress (critical user flows)
              │   (Slow)    │
           ┌─────────────────┐
           │  Integration    │  30% — Testcontainers + MockMvc
           │   (Medium)      │
        ┌─────────────────────┐
        │      Unit Tests      │  60% — JUnit5 + Mockito / Vitest + RTL
        │  (Fast, Isolated)   │
        └─────────────────────┘
```

---

## 2. Backend Testing (Spring Boot)

### 2.1 Unit Tests

**Framework:** JUnit 5 + Mockito  
**Target:** Service layer, utility classes, business rule validators  
**Convention:** File kết thúc bằng `Test.java`

```java
// Ví dụ: SeatHoldServiceTest.java
@ExtendWith(MockitoExtension.class)
class SeatHoldServiceTest {

    @Mock RedisTemplate<String, String> redisTemplate;
    @Mock BookingRepository bookingRepository;
    @InjectMocks SeatHoldService seatHoldService;

    @Test
    void holdSeats_whenSeatAlreadyHeld_thenThrowConflict() {
        // given: Redis SETNX returns false (seat held)
        when(redisTemplate.opsForValue().setIfAbsent(anyString(), anyString(), anyLong(), any()))
            .thenReturn(false);

        // when & then
        assertThrows(AppException.class, () ->
            seatHoldService.holdSeats(screeningId, List.of(seatId), userId));
    }
}
```

**Phạm vi:**
- `BookingService`: seat hold logic, booking creation, expiry
- `PaymentService`: idempotency check, booking status transition
- `LoyaltyService`: point calculation, voucher validation
- `KybService`: state machine transitions
- `JwtUtil`: token generation, validation, expiry

### 2.2 Integration Tests

**Framework:** Testcontainers + Spring Boot Test + MockMvc  
**Target:** Controller + Service + Repository (end-to-end một request)  
**Convention:** File kết thúc bằng `IT.java`

```java
// Ví dụ: BookingControllerIT.java
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class BookingControllerIT {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Container
    static GenericContainer<?> redis = new GenericContainer<>("redis:7").withExposedPorts(6379);

    @Autowired MockMvc mockMvc;

    @Test
    void createBooking_withValidRequest_returns201() throws Exception {
        mockMvc.perform(post("/api/v1/bookings")
            .contentType(APPLICATION_JSON)
            .header("Authorization", "Bearer " + memberToken)
            .content("""
                {"screeningId": "...", "seatIds": ["..."]}
            """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.status").value("PENDING_PAYMENT"));
    }
}
```

**Phạm vi:**
- Tất cả controllers với happy path + main error paths
- RabbitMQ message dispatch (dùng embedded RabbitMQ hoặc Testcontainers)
- Flyway migration correctness
- RBAC enforcement (401/403 scenarios)

### 2.3 Test Data

- Dùng `@BeforeEach` để seed test data qua Repository, không hardcode SQL
- Dùng `@Transactional` + `@Rollback` để clean up sau mỗi test
- **Không** share state giữa các tests

---

## 3. Frontend Testing (React)

### 3.1 Unit Tests

**Framework:** Vitest + React Testing Library (RTL)  
**Target:** Hooks, utility functions, Zod schemas, Zustand stores  

```ts
// Ví dụ: useSeatSelection.test.ts
describe('useSeatSelection', () => {
  it('không cho phép chọn quá 8 ghế', () => {
    const { result } = renderHook(() => useSeatSelection());
    act(() => {
      // Chọn 8 ghế
      for (let i = 0; i < 8; i++) result.current.toggleSeat(`seat-${i}`);
    });
    // Ghế thứ 9 không được chọn
    act(() => result.current.toggleSeat('seat-8'));
    expect(result.current.selectedSeats).toHaveLength(8);
  });
});
```

**Phạm vi:**
- `useSeatSelection`: max seats, couple rule
- `useBooking`: booking state, expiry countdown
- `priceCalculation` utils: discount stacking, loyalty deduction
- Zod schemas: form validation edge cases

### 3.2 Component Tests

**Framework:** Vitest + RTL + MSW (Mock Service Worker)

```ts
// Ví dụ: SeatMap.test.tsx
describe('SeatMap', () => {
  it('hiển thị ghế HELD màu vàng', async () => {
    server.use(
      http.get('/api/v1/screenings/:id/seat-map', () =>
        HttpResponse.json({ seats: [{ id: 'A1', status: 'HELD' }] }))
    );
    render(<SeatMap screeningId="test-id" />);
    await screen.findByTestId('seat-A1');
    expect(screen.getByTestId('seat-A1')).toHaveClass('seat--held');
  });
});
```

**Phạm vi:**
- `SeatMap`: seat status rendering, click interactions
- `BookingForm`: validation errors, submit state
- `PaymentGatewaySelector`: VNPay/MoMo/ZaloPay selection
- `LoyaltyWidget`: point balance, voucher apply

### 3.3 E2E Tests

**Framework:** Cypress  
**Target:** Critical user flows trên real browser  

**Test flows:**

| Flow | File |
|---|---|
| Guest đặt vé thành công (VNPay mock) | `cypress/e2e/guest-booking.cy.ts` |
| Member đặt vé + dùng voucher | `cypress/e2e/member-booking-voucher.cy.ts` |
| Brand Admin submit KYB | `cypress/e2e/kyb-onboarding.cy.ts` |
| Cinema Manager tạo suất chiếu | `cypress/e2e/create-screening.cy.ts` |
| Login, logout, JWT refresh | `cypress/e2e/auth-flow.cy.ts` |

```ts
// Ví dụ: guest-booking.cy.ts
describe('Guest Booking Flow', () => {
  it('đặt vé thành công và nhận email', () => {
    cy.visit('/movies');
    cy.contains('Avengers X').click();
    cy.contains('18:00').click();
    cy.get('[data-seat="E5"]').click();
    cy.contains('Tiếp tục').click();
    cy.get('[name="email"]').type('guest@test.com');
    cy.get('[name="phone"]').type('0901234567');
    cy.contains('VNPay').click();
    cy.contains('Xác nhận đặt vé').click();
    // VNPay mock callback
    cy.url().should('include', '/payment/return');
    cy.contains('Đặt vé thành công');
  });
});
```

---

## 4. Security Testing

| Test | Tool | Thực hiện khi |
|---|---|---|
| SQL Injection scan | OWASP ZAP | Trước mỗi release |
| XSS scan | OWASP ZAP | Trước mỗi release |
| JWT tampering test | Postman collection | Mỗi PR liên quan auth |
| RBAC permission matrix test | Integration tests | CI mỗi PR |
| Dependency vulnerability scan | `mvn dependency-check`, `pnpm audit` | CI hàng ngày |

---

## 5. Performance Testing (V2 scope)

- **Load testing:** k6 — simulate 500 concurrent users đặt vé cùng lúc
- **DB query analysis:** Hibernate SQL logging + EXPLAIN ANALYZE
- **Redis performance:** Monitor hit rate via Redis monitoring

---

## 6. Test Environments

| Test type | Environment | Database | External APIs |
|---|---|---|---|
| Unit | Local / CI | Mock / H2 in-memory | Mocked |
| Integration | CI | Testcontainers PostgreSQL | Mocked (WireMock) |
| E2E | Staging | Staging DB (seeded) | Sandbox APIs |

---

## 7. Coverage Targets

| Module | Target |
|---|---|
| `booking` service + seat hold | ≥ 95% |
| `payment` webhook handlers | ≥ 90% |
| `auth` + RBAC | ≥ 90% |
| `loyalty` points + vouchers | ≥ 85% |
| `cinema` + KYB state machine | ≥ 85% |
| Other modules | ≥ 75% |
| **Overall** | **≥ 80%** |

CI pipeline sẽ **fail** nếu coverage drop dưới threshold.

---

## 8. CI Test Gates

```yaml
# PR to develop:
- mvn test (unit + integration)        # BLOCKING
- pnpm test (vitest)                   # BLOCKING
- mvn dependency-check                 # BLOCKING (critical CVEs)
- pnpm audit --audit-level=high        # BLOCKING

# Merge develop → main:
- Tất cả PR gates ở trên              # BLOCKING
- Cypress E2E on Staging              # BLOCKING
- Manual QA sign-off                  # REQUIRED
```
