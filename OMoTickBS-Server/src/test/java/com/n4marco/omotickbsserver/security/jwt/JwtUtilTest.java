package com.n4marco.omotickbsserver.security.jwt;

import com.n4marco.omotickbsserver.shared.properties.JwtProperties;
import com.n4marco.omotickbsserver.user.entity.Role;
import com.n4marco.omotickbsserver.user.entity.User;
import com.n4marco.omotickbsserver.user.entity.UserRoleScope;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests cho JwtUtil (HS256).
 *
 * <p>Không dùng @SpringBootTest — test thuần logic, không cần context Spring.</p>
 * <p>Cùng package với JwtUtil để gọi được phương thức package-private {@code initKey()}.</p>
 */
class JwtUtilTest {

    // Base64 của chuỗi 46 bytes — đủ độ dài tối thiểu cho HS256 (>= 32 bytes sau decode)
    private static final String TEST_SECRET =
            "dGhpcy1pcy1hLXZlcnktbG9uZy10ZXN0LXNlY3JldC1mb3ItaHMyNTYtYWxnbw==";
    private static final long ACCESS_TTL_MS = 900_000L;  // 15 phút

    private JwtUtil jwtUtil;
    private User testUser;

    @BeforeEach
    void setUp() {
        JwtProperties props = new JwtProperties();
        props.setAccessTokenSecret(TEST_SECRET);
        props.setAccessTokenExpirationMs(ACCESS_TTL_MS);
        props.setRefreshTokenExpirationMs(604_800_000L);

        jwtUtil = new JwtUtil(props);
        jwtUtil.initKey();

        testUser = buildTestUser("test@example.com", "MEMBER");
    }

    // ─── generateAccessToken ──────────────────────────────────────────────────

    @Test
    @DisplayName("generateAccessToken — phải trả về token không rỗng")
    void generateAccessToken_shouldReturnNonBlankToken() {
        String token = jwtUtil.generateAccessToken(testUser);

        assertThat(token).isNotBlank();
    }

    @Test
    @DisplayName("generateAccessToken — token phải chứa đủ các claims cần thiết")
    void generateAccessToken_shouldContainExpectedClaims() {
        String token = jwtUtil.generateAccessToken(testUser);
        Claims claims = jwtUtil.validateToken(token);

        assertThat(claims.getSubject()).isEqualTo(testUser.getUserId().toString());
        assertThat(claims.get("role", String.class)).isEqualTo("MEMBER");
        assertThat(claims.get("email", String.class)).isEqualTo("test@example.com");
        assertThat(claims.getId()).isNotBlank();
    }

    // ─── validateToken ────────────────────────────────────────────────────────

    @Test
    @DisplayName("validateToken — token hợp lệ phải trả về claims không null")
    void validateToken_withValidToken_shouldReturnClaims() {
        String token = jwtUtil.generateAccessToken(testUser);

        Claims claims = jwtUtil.validateToken(token);

        assertThat(claims).isNotNull();
        assertThat(claims.getSubject()).isEqualTo(testUser.getUserId().toString());
    }

    // ─── tryValidateToken ─────────────────────────────────────────────────────

    @Test
    @DisplayName("tryValidateToken — token hợp lệ phải trả về claims không null")
    void tryValidateToken_withValidToken_shouldReturnClaims() {
        String token = jwtUtil.generateAccessToken(testUser);

        Claims claims = jwtUtil.validateToken(token);

        assertThat(claims).isNotNull();
    }

    @Test
    @DisplayName("validateToken — token bị giả mạo chữ ký phải throw JwtException")
    void validateToken_withTamperedSignature_shouldThrowJwtException() {
        String token = jwtUtil.generateAccessToken(testUser);
        String tampered = token + "x";  // phá chữ ký

        assertThatThrownBy(() -> jwtUtil.validateToken(tampered))
                .isInstanceOf(io.jsonwebtoken.JwtException.class);
    }

    @Test
    @DisplayName("validateToken — token hết hạn phải throw ExpiredJwtException")
    void validateToken_withExpiredToken_shouldThrowExpiredJwtException() {
        // Tạo JwtUtil thứ 2 với TTL âm để token hết hạn ngay lập tức
        JwtProperties expiredProps = new JwtProperties();
        expiredProps.setAccessTokenSecret(TEST_SECRET);
        expiredProps.setAccessTokenExpirationMs(-1L);
        expiredProps.setRefreshTokenExpirationMs(604_800_000L);

        JwtUtil expiredJwtUtil = new JwtUtil(expiredProps);
        expiredJwtUtil.initKey();

        String expiredToken = expiredJwtUtil.generateAccessToken(testUser);

        assertThatThrownBy(() -> jwtUtil.validateToken(expiredToken))
                .isInstanceOf(io.jsonwebtoken.ExpiredJwtException.class);
    }

    @Test
    @DisplayName("validateToken — chuỗi rỗng hoặc không phải JWT phải throw JwtException")
    void validateToken_withBlankOrInvalidToken_shouldThrowJwtException() {
        assertThatThrownBy(() -> jwtUtil.validateToken(""))
                .isInstanceOf(io.jsonwebtoken.JwtException.class);
        assertThatThrownBy(() -> jwtUtil.validateToken("not.a.jwt"))
                .isInstanceOf(io.jsonwebtoken.JwtException.class);
    }

    @Test
    @DisplayName("initKey - missing secret should throw clear error")
    void initKey_withMissingSecret_shouldThrowClearError() {
        JwtProperties props = new JwtProperties();
        props.setAccessTokenExpirationMs(ACCESS_TTL_MS);
        props.setRefreshTokenExpirationMs(604_800_000L);

        JwtUtil util = new JwtUtil(props);

        assertThatThrownBy(util::initKey)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Missing JWT_ACCESS_TOKEN_SECRET");
    }

    @Test
    @DisplayName("initKey - invalid base64 secret should throw clear error")
    void initKey_withInvalidSecret_shouldThrowClearError() {
        JwtProperties props = new JwtProperties();
        props.setAccessTokenSecret("not-base64");
        props.setAccessTokenExpirationMs(ACCESS_TTL_MS);
        props.setRefreshTokenExpirationMs(604_800_000L);

        JwtUtil util = new JwtUtil(props);

        assertThatThrownBy(util::initKey)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid JWT_ACCESS_TOKEN_SECRET");
    }

    // ─── getJti ───────────────────────────────────────────────────────────────

    @Test
    @DisplayName("getJti — phải trả về chuỗi UUID hợp lệ")
    void getJti_shouldMatchUuidPattern() {
        String token = jwtUtil.generateAccessToken(testUser);
        Claims claims = jwtUtil.validateToken(token);

        String jti = jwtUtil.getJti(claims);

        assertThat(jti).matches(
                "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
    }

    // ─── getRemainingTtlSeconds ───────────────────────────────────────────────

    @Test
    @DisplayName("getRemainingTtlSeconds — token mới phải có TTL dương")
    void getRemainingTtlSeconds_withFreshToken_shouldReturnPositive() {
        String token = jwtUtil.generateAccessToken(testUser);
        Claims claims = jwtUtil.validateToken(token);

        long ttl = jwtUtil.getRemainingTtlSeconds(claims);

        assertThat(ttl).isPositive();
        assertThat(ttl).isLessThanOrEqualTo(ACCESS_TTL_MS / 1000);
    }

    // ─── Helper ───────────────────────────────────────────────────────────────

    private User buildTestUser(String email, String roleName) {
        Role role = new Role();
        role.setRoleName(roleName);

        UserRoleScope scope = new UserRoleScope();
        scope.setRole(role);

        return User.builder()
                .userId(UUID.randomUUID())
                .email(email)
                .fullName("Test User")
                .passwordHash("$2a$12$hashed")
                .isActive(true)
                .roleScopes(List.of(scope))
                .build();
    }
}
