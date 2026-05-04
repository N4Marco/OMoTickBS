package com.n4marco.omotickbsserver.auth.service;

import com.n4marco.omotickbsserver.auth.dto.*;
import com.n4marco.omotickbsserver.security.jwt.JwtUtil;
import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.user.entity.User;
import com.n4marco.omotickbsserver.user.entity.UserRoleScope;
import com.n4marco.omotickbsserver.user.repository.RoleRepository;
import com.n4marco.omotickbsserver.user.repository.UserRepository;
import com.n4marco.omotickbsserver.user.repository.UserRoleScopeRepository;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.WebUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String REFRESH_KEY_PREFIX = "refresh:";
    private static final String BLACKLIST_KEY_PREFIX = "blacklist:";
    private static final String REFRESH_COOKIE_NAME = "refresh_token";
    private static final String REFRESH_COOKIE_PATH = "/api/v1/auth/refresh";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleScopeRepository userRoleScopeRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final StringRedisTemplate redisTemplate;

    // ─── Đăng ký tài khoản ───────────────────────────────────────────────────

    @Transactional
    public RegisterResponse register(RegisterRequest req) {
        if (userRepository.existsByEmail(req.email())) {
            throw AppException.conflict("ERR_EMAIL_ALREADY_EXISTS", "Email đã được sử dụng.");
        }
        if (req.phoneNumber() != null && !req.phoneNumber().isBlank()
                && userRepository.existsByPhone(req.phoneNumber())) {
            throw AppException.conflict("ERR_CONFLICT", "Số điện thoại đã được sử dụng.");
        }

        User user = User.builder()
                .email(req.email())
                .fullName(req.fullName())
                .phone(req.phoneNumber() != null && !req.phoneNumber().isBlank() ? req.phoneNumber() : null)
                .passwordHash(passwordEncoder.encode(req.password()))
                .isActive(true)
                .build();

        user = userRepository.save(user);

        // Gán quyền MEMBER ở phạm vi toàn hệ thống
        var memberRole = roleRepository.findByRoleName("MEMBER")
                .orElseThrow(() -> new IllegalStateException("MEMBER role not seeded in DB."));

        UserRoleScope scope = new UserRoleScope();
        scope.setUser(user);
        scope.setRole(memberRole);
        userRoleScopeRepository.save(scope);

        log.info("New member registered: {}", user.getEmail());
        return new RegisterResponse(user.getUserId(), user.getEmail());
    }

    // ─── Đăng nhập ────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public AuthTokenResponse login(LoginRequest req, HttpServletResponse response) {
        User user = userRepository.findByEmailWithRoles(req.email())
                .orElseThrow(() -> AppException.unauthorized("ERR_INVALID_CREDENTIALS", "Email hoặc mật khẩu không đúng."));

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw AppException.unauthorized("ERR_INVALID_CREDENTIALS", "Email hoặc mật khẩu không đúng.");
        }

        if (!user.isActive()) {
            throw AppException.unauthorized("ERR_UNAUTHORIZED", "Tài khoản đã bị khóa.");
        }

        String accessToken = jwtUtil.generateAccessToken(user);
        issueRefreshToken(user.getUserId(), response);

        return AuthTokenResponse.withUser(accessToken, UserDto.from(user));
    }

    // ─── Đăng xuất ────────────────────────────────────────────────────────────

    public void logout(Claims claims, HttpServletRequest request, HttpServletResponse response) {
        // 1. Đưa access token hiện tại (JTI) vào blacklist
        String jti = jwtUtil.getJti(claims);
        long ttl = jwtUtil.getRemainingTtlSeconds(claims);
        if (ttl > 0) {
            redisTemplate.opsForValue().set(
                    BLACKLIST_KEY_PREFIX + jti, "1", ttl, TimeUnit.SECONDS);
        }

        // 2. Xoá refresh token khỏi Redis
        String userId = claims.getSubject();
        String pattern = REFRESH_KEY_PREFIX + userId + ":*";
        var keys = redisTemplate.keys(pattern);
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }

        // 3. Xoá cookie HttpOnly
        clearRefreshCookie(response);
    }

    // ─── Làm mới access token ────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public AuthTokenResponse refresh(HttpServletRequest request, HttpServletResponse response) {
        Cookie cookie = WebUtils.getCookie(request, REFRESH_COOKIE_NAME);
        if (cookie == null) {
            throw AppException.unauthorized("ERR_UNAUTHORIZED", "Refresh token không tồn tại.");
        }

        String rawToken = cookie.getValue();
        String hashed = sha256(rawToken);

        // Tìm userId sở hữu refresh token này
        // Định dạng key: refresh:{userId}:{hash}
        // Tìm bằng cursor — với volume thấp thì scan là đủ, Phase 2 sẽ tối ưu sau
        String keyPattern = REFRESH_KEY_PREFIX + "*:" + hashed;
        var matchingKeys = redisTemplate.keys(keyPattern);

        if (matchingKeys == null || matchingKeys.isEmpty()) {
            clearRefreshCookie(response);
            throw AppException.unauthorized("ERR_UNAUTHORIZED", "Refresh token không hợp lệ hoặc đã hết hạn.");
        }

        String key = matchingKeys.iterator().next();
        // key = "refresh:{userId}:{hash}" → tách userId
        String[] parts = key.split(":");
        UUID userId = UUID.fromString(parts[1]);

        User user = userRepository.findByEmailWithRoles(
                userRepository.findById(userId)
                        .map(User::getEmail)
                        .orElseThrow(() -> AppException.unauthorized("ERR_UNAUTHORIZED", "Người dùng không tồn tại."))
        ).orElseThrow(() -> AppException.unauthorized("ERR_UNAUTHORIZED", "Người dùng không tồn tại."));

        // Xoay vòng: xoá refresh token cũ, phát hành refresh token mới
        redisTemplate.delete(key);
        String newAccessToken = jwtUtil.generateAccessToken(user);
        issueRefreshToken(user.getUserId(), response);

        return AuthTokenResponse.accessOnly(newAccessToken);
    }

    // ─── Hàm tiện ích ────────────────────────────────────────────────────────

    private void issueRefreshToken(UUID userId, HttpServletResponse response) {
        String rawToken = UUID.randomUUID().toString();
        String hashed = sha256(rawToken);
        long ttlSeconds = 7 * 24 * 60 * 60L; // 7 ngày

        redisTemplate.opsForValue().set(
                REFRESH_KEY_PREFIX + userId + ":" + hashed,
                "1",
                ttlSeconds,
                TimeUnit.SECONDS
        );

        // Cookie HttpOnly — JS không thể đọc được
        String cookieHeader = String.format(
                "%s=%s; HttpOnly; SameSite=Lax; Path=%s; Max-Age=%d",
                REFRESH_COOKIE_NAME, rawToken, REFRESH_COOKIE_PATH, ttlSeconds
        );
        response.addHeader("Set-Cookie", cookieHeader);
    }

    private void clearRefreshCookie(HttpServletResponse response) {
        String cookieHeader = String.format(
                "%s=; HttpOnly; SameSite=Lax; Path=%s; Max-Age=0",
                REFRESH_COOKIE_NAME, REFRESH_COOKIE_PATH
        );
        response.addHeader("Set-Cookie", cookieHeader);
    }

    private String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
