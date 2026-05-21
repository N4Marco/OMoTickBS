package com.n4marco.omotickbsserver.unitTests.auth;

import com.n4marco.omotickbsserver.auth.dto.AuthTokenResponse;
import com.n4marco.omotickbsserver.auth.dto.LoginRequest;
import com.n4marco.omotickbsserver.auth.dto.RegisterRequest;
import com.n4marco.omotickbsserver.auth.dto.RegisterResponse;
import com.n4marco.omotickbsserver.auth.service.AuthService;
import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.exception.ErrorCode;
import com.n4marco.omotickbsserver.shared.util.CookieUtil;
import com.n4marco.omotickbsserver.shared.util.JwtUtil;
import com.n4marco.omotickbsserver.user.entity.Role;
import com.n4marco.omotickbsserver.user.entity.User;
import com.n4marco.omotickbsserver.user.entity.UserRoleScope;
import com.n4marco.omotickbsserver.user.repository.RoleRepository;
import com.n4marco.omotickbsserver.user.repository.UserRepository;
import com.n4marco.omotickbsserver.user.repository.UserRoleScopeRepository;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private UserRoleScopeRepository userRoleScopeRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtUtil jwtUtil;
    @Mock private StringRedisTemplate redisTemplate;
    @Mock private ValueOperations<String, String> valueOperations;
    @Mock private CookieUtil cookieUtil;
    @InjectMocks private AuthService authService;

    private static final UUID USER_ID = UUID.randomUUID();
    private static final String EMAIL = "test@example.com";
    private static final String PASSWORD = "password123";
    private static final String PASSWORD_HASH = "$2a$12$hashed";

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    // ─── register ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("register — email mới tạo user với role member")
    void register_withNewEmail_shouldSaveUserAndReturnResponse() {
        RegisterRequest req = new RegisterRequest("Nguyễn Test", EMAIL, null, PASSWORD);
        Role memberRole = buildRole("MEMBER");
        User savedUser = buildActiveUser();

        when(userRepository.existsByEmail(EMAIL)).thenReturn(false);
        when(roleRepository.findByRoleName("MEMBER")).thenReturn(memberRole);
        when(passwordEncoder.encode(PASSWORD)).thenReturn(PASSWORD_HASH);
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        RegisterResponse result = authService.register(req);

        assertThat(result).isNotNull();
        assertThat(result.email()).isEqualTo(EMAIL);
        verify(userRepository).save(any(User.class));
        verify(userRoleScopeRepository).save(any(UserRoleScope.class));
    }

    @Test
    @DisplayName("register — email tồn tại ném AppException CONFLICT")
    void register_withExistingEmail_shouldThrowConflict() {
        RegisterRequest req = new RegisterRequest("Test", EMAIL, null, PASSWORD);
        when(userRepository.existsByEmail(EMAIL)).thenReturn(true);

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> {
                    AppException appEx = (AppException) ex;
                    assertThat(appEx.getErrorCode().getCode()).isEqualTo(ErrorCode.CONFLICT.getCode());
                });
    }

    @Test
    @DisplayName("register — số điện thoại trùng ném AppException CONFLICT")
    void register_withExistingPhone_shouldThrowConflict() {
        String phone = "0901234567";
        RegisterRequest req = new RegisterRequest("Test", "new@example.com", phone, PASSWORD);

        when(userRepository.existsByEmail("new@example.com")).thenReturn(false);
        when(userRepository.existsByPhone(phone)).thenReturn(true);

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(
                        ((AppException) ex).getErrorCode().getCode()).isEqualTo(ErrorCode.CONFLICT.getCode()));
    }

    // ─── login ────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("login — thông tin đúng trả về accessToken và set HttpOnly cookie")
    void login_withValidCredentials_shouldReturnTokenAndSetCookie() {
        LoginRequest req = new LoginRequest(EMAIL, PASSWORD);
        User user = buildActiveUser();
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(userRepository.findByEmailWithRoles(EMAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(PASSWORD, PASSWORD_HASH)).thenReturn(true);
        when(jwtUtil.generateAccessToken(user)).thenReturn("mock.access.token");
        when(jwtUtil.getRefreshTokenTtl()).thenReturn(604800L);
        doNothing().when(valueOperations).set(anyString(), anyString(), anyLong(), any(TimeUnit.class));
        doAnswer(invocation -> {
            HttpServletResponse resp = invocation.getArgument(0);
            String token = invocation.getArgument(1);
            resp.addHeader("Set-Cookie", "refresh_token=" + token + "; HttpOnly");
            return null;
        }).when(cookieUtil).addRefreshCookie(any(), anyString(), anyLong());

        AuthTokenResponse result = authService.login(req, response);

        assertThat(result.accessToken()).isEqualTo("mock.access.token");

        assertThat(response.getHeader("Set-Cookie")).contains("refresh_token");
        assertThat(response.getHeader("Set-Cookie")).contains("HttpOnly");
    }

    @Test
    @DisplayName("login — sai mật khẩu ném AppException UNAUTHORIZED")
    void login_withWrongPassword_shouldThrowUnauthorized() {
        LoginRequest req = new LoginRequest(EMAIL, "wrong-password");
        User user = buildActiveUser();
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(userRepository.findByEmailWithRoles(EMAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-password", PASSWORD_HASH)).thenReturn(false);

        assertThatThrownBy(() -> authService.login(req, response))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> {
                    AppException appEx = (AppException) ex;
                    assertThat(appEx.getErrorCode().getHttpStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
                    assertThat(appEx.getErrorCode().getCode()).isEqualTo("ERR_INVALID_CREDENTIALS");
                });
    }

    @Test
    @DisplayName("login — tài khoản bị khóa ném AppException ACCOUNT_LOCKED")
    void login_withInactiveUser_shouldThrowAccountLocked() {
        LoginRequest req = new LoginRequest(EMAIL, PASSWORD);
        User inactiveUser = buildInactiveUser();
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(userRepository.findByEmailWithRoles(EMAIL)).thenReturn(Optional.of(inactiveUser));
        when(passwordEncoder.matches(PASSWORD, PASSWORD_HASH)).thenReturn(true);

        assertThatThrownBy(() -> authService.login(req, response))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> {
                    AppException appEx = (AppException) ex;
                    assertThat(appEx.getErrorCode().getCode()).isEqualTo(ErrorCode.ACCOUNT_LOCKED.getCode());
                });
    }

    // ─── logout ───────────────────────────────────────────────────────────────

    @Test
    @DisplayName("logout — blacklist JTI vào Redis và clear cookie")
    void logout_shouldBlacklistJtiAndClearCookie() {
        String jti = UUID.randomUUID().toString();
        Claims claims = mock(Claims.class);
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwtUtil.getJti(claims)).thenReturn(jti);
        when(jwtUtil.getRemainingTtlSeconds(claims)).thenReturn(900L);
        when(claims.getSubject()).thenReturn(USER_ID.toString());
        when(redisTemplate.keys(anyString())).thenReturn(Set.of());
        doAnswer(invocation -> {
            HttpServletResponse resp = invocation.getArgument(0);
            resp.addHeader("Set-Cookie", "refresh_token=; Max-Age=0");
            return null;
        }).when(cookieUtil).clearRefreshCookie(any());

        authService.logout(claims, response);

        // Kiểm tra JTI được thêm vào blacklist
        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        verify(valueOperations).set(keyCaptor.capture(), eq("1"), eq(900L), eq(TimeUnit.SECONDS));
        assertThat(keyCaptor.getValue()).isEqualTo("blacklist:" + jti);

        assertThat(response.getHeader("Set-Cookie")).contains("Max-Age=0");
    }

    // ─── refresh ──────────────────────────────────────────────────────────────

    @Test
    @DisplayName("refresh — cookie hợp lệ trả về access token mới và xóa token cũ")
    void refresh_withValidCookie_shouldReturnNewAccessToken() {
        String rawToken = "valid-refresh-token-uuid";
        User user = buildActiveUser();
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        request.setCookies(new Cookie("refresh_token", rawToken));

        String hash = sha256(rawToken);
        String redisKey = "refresh:" + USER_ID + ":" + hash;

        when(cookieUtil.getRefreshToken(any())).thenReturn(rawToken);
        when(jwtUtil.getRefreshTokenTtl()).thenReturn(604800L);
        doAnswer(invocation -> {
            HttpServletResponse resp = invocation.getArgument(0);
            String token = invocation.getArgument(1);
            resp.addHeader("Set-Cookie", "refresh_token=" + token + "; HttpOnly");
            return null;
        }).when(cookieUtil).addRefreshCookie(any(), anyString(), anyLong());

        when(redisTemplate.keys(anyString())).thenReturn(Set.of(redisKey));
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userRepository.findByEmailWithRoles(EMAIL)).thenReturn(Optional.of(user));
        when(redisTemplate.delete(anyString())).thenReturn(true);
        when(jwtUtil.generateAccessToken(user)).thenReturn("new.access.token");
        doNothing().when(valueOperations).set(anyString(), anyString(), anyLong(), any(TimeUnit.class));

        AuthTokenResponse result = authService.refresh(request, response);

        assertThat(result.accessToken()).isEqualTo("new.access.token");

        verify(redisTemplate).delete(redisKey);
    }

    @Test
    @DisplayName("refresh — không có cookie ném AppException UNAUTHORIZED")
    void refresh_withMissingCookie_shouldThrowUnauthorized() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(cookieUtil.getRefreshToken(any())).thenReturn(null);

        assertThatThrownBy(() -> authService.refresh(request, response))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> {
                    AppException appEx = (AppException) ex;
                    assertThat(appEx.getErrorCode().getCode()).isEqualTo(ErrorCode.UNAUTHORIZED.getCode());
                });
    }

    // ─── Helper builders ──────────────────────────────────────────────────────

    private User buildActiveUser() {
        Role role = new Role();
        role.setRoleName("MEMBER");

        UserRoleScope scope = new UserRoleScope();
        scope.setRole(role);

        return User.builder()
                .id(USER_ID)
                .email(EMAIL)
                .fullName("Test User")
                .passwordHash(PASSWORD_HASH)
                .isActive(true)
                .userRoleScopes(List.of(scope))
                .build();
    }

    private User buildInactiveUser() {
        Role role = new Role();
        role.setRoleName("MEMBER");

        UserRoleScope scope = new UserRoleScope();
        scope.setRole(role);

        return User.builder()
                .id(USER_ID)
                .email(EMAIL)
                .fullName("Test User")
                .passwordHash(PASSWORD_HASH)
                .isActive(false)
                .userRoleScopes(List.of(scope))
                .build();
    }

    private Role buildRole(String name) {
        Role role = new Role();
        role.setRoleName(name);
        return role;
    }

    private String sha256(String input) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(hash);
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
