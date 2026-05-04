# Backend Structure — OMoTickBS Server

> Spring Boot 3.x (Java 21), Modular Monolith pattern.  
> Package root: `com.omotickbs`

---

## 1. Thư mục dự án (Project Directory)

```
OMoTickBS-Server/
├── pom.xml                              # Maven parent POM
├── Dockerfile
├── .env.example
└── src/
    └── main/
        ├── java/com/omotickbs/
        │   ├── OmoTickBSApplication.java       # @SpringBootApplication entry point
        │   ├── config/                         # Global configs
        │   │   ├── SecurityConfig.java
        │   │   ├── RedisConfig.java
        │   │   ├── RabbitMQConfig.java
        │   │   ├── CloudinaryConfig.java
        │   │   ├── WebConfig.java              # CORS
        │   │   └── DataSeeder.java             # CommandLineRunner — seed data
        │   ├── shared/                         # Cross-cutting concerns
        │   │   ├── exception/
        │   │   │   ├── GlobalExceptionHandler.java
        │   │   │   ├── AppException.java
        │   │   │   └── ErrorCode.java          # Enum of all ERR_* codes
        │   │   ├── response/
        │   │   │   └── ApiResponse.java        # Generic wrapper
        │   │   ├── util/
        │   │   │   ├── JwtUtil.java
        │   │   │   └── SlugUtil.java
        │   │   └── validator/
        │   │       └── PhoneValidator.java
        │   │
        │   ├── auth/                           # Module: Auth & JWT
        │   │   ├── controller/AuthController.java
        │   │   ├── service/AuthService.java
        │   │   ├── dto/
        │   │   │   ├── LoginRequest.java
        │   │   │   ├── LoginResponse.java
        │   │   │   └── RegisterRequest.java
        │   │   └── filter/JwtAuthFilter.java
        │   │
        │   ├── user/                           # Module: User & Profile
        │   │   ├── controller/UserController.java
        │   │   ├── service/UserService.java
        │   │   ├── repository/UserRepository.java
        │   │   ├── entity/User.java
        │   │   └── dto/
        │   │       ├── UserProfileResponse.java
        │   │       └── UpdateProfileRequest.java
        │   │
        │   ├── brand/                          # Module: Brand (Cinema Company)
        │   │   ├── controller/BrandController.java
        │   │   ├── service/BrandService.java
        │   │   ├── repository/BrandRepository.java
        │   │   ├── entity/Brand.java
        │   │   └── dto/
        │   │
        │   ├── cinema/                         # Module: Cinema + KYB
        │   │   ├── controller/
        │   │   │   ├── CinemaController.java
        │   │   │   └── KybController.java
        │   │   ├── service/
        │   │   │   ├── CinemaService.java
        │   │   │   └── KybService.java
        │   │   ├── repository/
        │   │   │   ├── CinemaRepository.java
        │   │   │   └── CinemaVerificationDocumentRepository.java
        │   │   ├── entity/
        │   │   │   ├── Cinema.java
        │   │   │   └── CinemaVerificationDocument.java
        │   │   └── dto/
        │   │
        │   ├── movie/                          # Module: Movie Catalog + Distribution
        │   │   ├── controller/MovieController.java
        │   │   ├── service/MovieService.java
        │   │   ├── repository/
        │   │   │   ├── MovieRepository.java
        │   │   │   ├── GenreRepository.java
        │   │   │   ├── BrandMovieRepository.java
        │   │   │   └── CinemaMovieRepository.java
        │   │   ├── entity/
        │   │   │   ├── Movie.java
        │   │   │   ├── Genre.java
        │   │   │   ├── BrandMovie.java         # brand_movies join entity
        │   │   │   └── CinemaMovie.java        # cinema_movies join entity
        │   │   └── dto/
        │   │
        │   ├── room/                           # Module: Room, SeatType, Seat
        │   │   ├── controller/
        │   │   │   ├── RoomController.java
        │   │   │   └── SeatTypeController.java
        │   │   ├── service/
        │   │   │   ├── RoomService.java
        │   │   │   └── SeatTypeService.java
        │   │   ├── repository/
        │   │   │   ├── RoomRepository.java
        │   │   │   ├── SeatTypeRepository.java
        │   │   │   └── SeatRepository.java
        │   │   ├── entity/
        │   │   │   ├── Room.java
        │   │   │   ├── SeatType.java
        │   │   │   └── Seat.java
        │   │   └── dto/
        │   │
        │   ├── screening/                      # Module: Screenings + SeatStatus
        │   │   ├── controller/ScreeningController.java
        │   │   ├── service/ScreeningService.java
        │   │   ├── repository/
        │   │   │   ├── ScreeningRepository.java
        │   │   │   └── ScreeningSeatStatusRepository.java
        │   │   ├── entity/
        │   │   │   ├── Screening.java
        │   │   │   └── ScreeningSeatStatus.java
        │   │   └── dto/
        │   │
        │   ├── booking/                        # Module: Booking + Seat Hold
        │   │   ├── controller/BookingController.java
        │   │   ├── service/
        │   │   │   ├── BookingService.java
        │   │   │   └── SeatHoldService.java    # Redis seat hold logic
        │   │   ├── scheduler/BookingExpiryScheduler.java
        │   │   ├── repository/
        │   │   │   ├── BookingRepository.java
        │   │   │   └── BookingItemRepository.java
        │   │   ├── entity/
        │   │   │   ├── Booking.java
        │   │   │   └── BookingItem.java
        │   │   └── dto/
        │   │
        │   ├── payment/                        # Module: Payment Gateways + Webhooks
        │   │   ├── controller/
        │   │   │   ├── PaymentController.java
        │   │   │   ├── VNPayWebhookController.java
        │   │   │   ├── MoMoWebhookController.java
        │   │   │   └── ZaloPayWebhookController.java
        │   │   ├── service/
        │   │   │   ├── PaymentService.java
        │   │   │   ├── VNPayService.java
        │   │   │   └── MoMoService.java
        │   │   ├── repository/
        │   │   │   ├── PaymentTransactionRepository.java
        │   │   │   └── PaymentEventRepository.java
        │   │   ├── entity/
        │   │   │   ├── PaymentTransaction.java
        │   │   │   └── PaymentEvent.java
        │   │   └── dto/
        │   │
        │   ├── loyalty/                        # Module: Loyalty Points + Vouchers
        │   │   ├── controller/LoyaltyController.java
        │   │   ├── service/LoyaltyService.java
        │   │   ├── repository/
        │   │   │   ├── LoyaltyAccountRepository.java
        │   │   │   ├── LoyaltyTransactionRepository.java
        │   │   │   └── VoucherRepository.java
        │   │   ├── entity/
        │   │   │   ├── LoyaltyAccount.java
        │   │   │   ├── LoyaltyTransaction.java
        │   │   │   └── Voucher.java
        │   │   └── dto/
        │   │
        │   ├── notification/                   # Module: Async Notifications
        │   │   ├── consumer/
        │   │   │   ├── BookingConfirmConsumer.java
        │   │   │   ├── SeatReleaseConsumer.java
        │   │   │   └── KybNotificationConsumer.java
        │   │   └── service/
        │   │       ├── EmailService.java       # Resend API
        │   │       └── PushService.java        # Firebase FCM
        │   │
        │   └── event/                          # Module: Cinema Events
        │       ├── controller/EventController.java
        │       ├── service/EventService.java
        │       ├── repository/EventRepository.java
        │       ├── entity/CinemaEvent.java
        │       └── dto/
        │
        └── resources/
            ├── application.yml
            ├── application-dev.yml
            ├── application-prod.yml
            └── db/migration/              # Flyway SQL migrations
                ├── V1__create_rbac.sql
                ├── V2__create_brand_cinema.sql
                ├── V3__create_movies.sql
                ├── V4__create_rooms_seats.sql
                ├── V5__create_screenings.sql
                ├── V6__create_bookings_payments.sql
                └── V7__create_loyalty_events.sql
```

---

## 2. Layer Pattern

Mỗi module tuân thủ layer pattern sau (từ ngoài vào trong):

```
HTTP Request
    ↓
[Controller]       # @RestController — nhận request, validate DTO, gọi Service
    ↓
[Service]          # @Service — business logic, transaction boundary
    ↓
[Repository]       # @Repository (Spring Data JPA) — DB operations
    ↓
[Entity]           # @Entity (Hibernate) — DB mapping
```

**Nguyên tắc:**
- Controller **không** chứa logic — chỉ validate input và gọi service
- Service là nơi duy nhất `@Transactional`
- Entity **không** bị expose ra ngoài — luôn map sang DTO
- Repository chỉ có query methods, không có business logic

---

## 3. Naming Conventions (Java)

| Thành phần | Convention | Ví dụ |
|---|---|---|
| Class (Entity) | `PascalCase` | `Booking`, `PaymentTransaction` |
| Controller | `PascalCase` + `Controller` | `BookingController` |
| Service | `PascalCase` + `Service` | `BookingService` |
| Repository | `PascalCase` + `Repository` | `BookingRepository` |
| DTO (Request) | `PascalCase` + `Request` | `CreateBookingRequest` |
| DTO (Response) | `PascalCase` + `Response` | `BookingDetailResponse` |
| Methods | `camelCase` | `createBooking()`, `findByStatus()` |
| Constants | `SCREAMING_SNAKE_CASE` | `SEAT_HOLD_TTL_SECONDS` |
| DB columns → Field | `snake_case` → `camelCase` | `created_at` → `createdAt` |

---

## 4. DTO Pattern

```java
// Request DTO — validate incoming data
public record CreateBookingRequest(
    @NotNull UUID screeningId,
    @Size(min = 1, max = 8) List<UUID> seatIds,
    UUID voucherId, // nullable
    String guestEmail,
    String guestPhone
) {}

// Response DTO — never expose Entity directly
public record BookingResponse(
    UUID id,
    String status,
    LocalDateTime expiresAt,
    List<BookingItemResponse> items,
    BigDecimal totalAmount
) {}
```

---

## 5. Exception Handling

```java
// AppException — business logic errors
throw new AppException(ErrorCode.SEAT_ALREADY_HELD);

// GlobalExceptionHandler — maps AppException → ApiResponse
@ExceptionHandler(AppException.class)
public ResponseEntity<ApiResponse<Void>> handleAppException(AppException ex) {
    return ResponseEntity
        .status(ex.getErrorCode().getHttpStatus())
        .body(ApiResponse.error(ex.getErrorCode().getCode(), ex.getMessage()));
}

// ApiResponse — standard wrapper
{
  "success": false,
  "errorCode": "ERR_SEAT_ALREADY_HELD",
  "message": "Ghế đã được giữ bởi người dùng khác",
  "data": null
}
```

---

## 6. Security — Permission Annotation

```java
// Custom annotation + AOP — enforce RBAC at method level
@RequiresPermission(Permission.BOOKING_READ)
public BookingDetailResponse getBooking(UUID bookingId) { ... }

// Permission Enum maps to roles
public enum Permission {
    BOOKING_READ(Set.of(Role.MEMBER, Role.CINEMA_MANAGER, Role.BRAND_ADMIN, Role.SUPER_ADMIN)),
    CINEMA_MANAGE(Set.of(Role.CINEMA_MANAGER, Role.BRAND_ADMIN, Role.SUPER_ADMIN)),
    KYB_APPROVE(Set.of(Role.SUPER_ADMIN)),
    ...
}
```

---

## 7. RabbitMQ Message Consumers

```java
@RabbitListener(queues = RabbitMQConfig.BOOKING_CONFIRM_QUEUE)
public void handleBookingConfirm(BookingConfirmMessage message) {
    // 1. Mark screening_seat_status as BOOKED
    // 2. Send QR email via Resend
    // 3. Accrue loyalty points
}

@RabbitListener(queues = RabbitMQConfig.BOOKING_RELEASE_QUEUE)
public void handleSeatRelease(SeatReleaseMessage message) {
    // Release Redis keys + update screening_seat_status to AVAILABLE
}
```

---

## 8. Flyway Migration Rules

- File name format: `V{version}__{description}.sql` (2 underscores)
- Migrations **không được sửa** sau khi đã commit lên nhánh develop
- Thêm data migration: tạo file mới `V{next}__seed_...sql`
- Rollback: dùng `undo migration` script riêng (không sửa file gốc)
- **Không đặt seed dữ liệu nhạy cảm (tài khoản admin) trong migration files** — dùng `DataSeeder` (xem mục config/) với env vars `SETUP_ADMIN_EMAIL` / `SETUP_ADMIN_PASSWORD`

---

## 9. Quy ước Global API Prefix

Base URL `/api/v1` được thiết lập tại một chỗ duy nhất:

```properties
# application.properties
server.servlet.context-path=/api/v1
```

Controllers **không lặp lại** prefix này trong `@RequestMapping`:

```java
// ✅ Đúng
@RequestMapping("auth")

// ❌ Sai — lặp prefix
@RequestMapping("/api/v1/auth")
```

Tương tự, `requestMatchers` trong `SecurityConfig` dùng path ngắn (Spring Security strip context-path trước khi match):

```java
.requestMatchers("/auth/**").permitAll()
```
