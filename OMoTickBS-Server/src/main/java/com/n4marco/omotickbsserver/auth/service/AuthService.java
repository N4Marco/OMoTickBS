package com.n4marco.omotickbsserver.auth.service;

import com.n4marco.omotickbsserver.auth.dto.*;
import com.n4marco.omotickbsserver.shared.util.CookieUtil;
import com.n4marco.omotickbsserver.shared.util.JwtUtil;
import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.exception.ErrorCode;
import com.n4marco.omotickbsserver.user.entity.Role;
import com.n4marco.omotickbsserver.user.entity.User;
import com.n4marco.omotickbsserver.user.entity.UserRoleScope;
import com.n4marco.omotickbsserver.user.repository.RoleRepository;
import com.n4marco.omotickbsserver.user.repository.UserRepository;
import com.n4marco.omotickbsserver.user.repository.UserRoleScopeRepository;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String REFRESH_KEY_PREFIX = "refresh:";
    private static final String BLACKLIST_KEY_PREFIX = "blacklist:";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleScopeRepository userRoleScopeRepository;

    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final CookieUtil cookieUtil;
    private final StringRedisTemplate redisTemplate;

    /**
     * Đăng ký tài khoản người dùng mới.
     *
     * @param req Đối tượng chứa thông tin đăng ký (email, tên, mật khẩu, ...)
     * @return Đối tượng chứa ID và email của người dùng mới
     * @throws AppException nếu email hoặc số điện thoại đã tồn tại
     */
    @Transactional
    public RegisterResponse register(RegisterRequest req) {
        if (userRepository.existsByEmail(req.email())) {
            throw new AppException(ErrorCode.EMAIL_ALREADY_EXISTS);
        }
        if (req.phoneNumber() != null &&
                !req.phoneNumber().isBlank() &&
                userRepository.existsByPhone(req.phoneNumber())
        ) {
            throw new AppException(ErrorCode.CONFLICT);
        }

        User user = User.builder()
                .email(req.email())
                .fullName(req.fullName())
                .phone(req.phoneNumber() != null && !req.phoneNumber().isBlank() ? req.phoneNumber() : null)
                .passwordHash(passwordEncoder.encode(req.password()))
                .isActive(true)
                .build();

        user = userRepository.save(user);

        Role memberRole = roleRepository.findByRoleName("MEMBER");
        UserRoleScope userRoleScope = new UserRoleScope();
        userRoleScope.setUser(user);
        userRoleScope.setRole(memberRole);
        userRoleScopeRepository.save(userRoleScope);

        return RegisterResponse.from(user);
    }

    /**
     * Xác thực thông tin đăng nhập và tạo token.
     *
     * @param req Đối tượng chứa thông tin đăng nhập (email, mật khẩu)
     * @param response Đối tượng HttpServletResponse để thiết lập cookie refresh token
     * @return Đối tượng chứa access token và thông tin người dùng
     * @throws AppException nếu thông tin đăng nhập sai hoặc tài khoản bị khóa
     */
    @Transactional(readOnly = true)
    public AuthTokenResponse login(LoginRequest req, HttpServletResponse response) {
        User user = userRepository.findByEmailWithRoles(req.email())
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_CREDENTIALS));

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new AppException(ErrorCode.INVALID_CREDENTIALS);
        }

        if (!user.isActive()) {
            throw new AppException(ErrorCode.ACCOUNT_LOCKED);
        }

        String accessToken = jwtUtil.generateAccessToken(user);
        issueRefreshToken(user.getUserId(), response);

        return AuthTokenResponse.withUser(accessToken, UserDto.from(user));
    }

    /**
     * Xử lý đăng xuất bằng cách đưa access token vào blacklist và xóa refresh token.
     *
     * @param claims Thông tin token hiện tại của người dùng
     * @param request Đối tượng HttpServletRequest
     * @param response Đối tượng HttpServletResponse để xóa cookie
     */
    public void logout(Claims claims, HttpServletRequest request, HttpServletResponse response) {
        // 1. Đưa access token hiện tại (JTI) vào blacklist
        String jti = jwtUtil.getJti(claims);
        long ttl = jwtUtil.getRemainingTtlSeconds(claims);
        if (ttl > 0) {
            redisTemplate.opsForValue().set(BLACKLIST_KEY_PREFIX + jti, "1", ttl, TimeUnit.SECONDS);
        }

        // 2. Xoá refresh token khỏi Redis
        String userId = claims.getSubject();
        String pattern = REFRESH_KEY_PREFIX + userId + ":*";
        var keys = redisTemplate.keys(pattern);
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }

        // 3. Xoá cookie HttpOnly
        cookieUtil.clearRefreshCookie(response);
    }

    /**
     * Làm mới access token bằng refresh token lưu trong cookie.
     *
     * @param request Đối tượng HttpServletRequest để lấy cookie
     * @param response Đối tượng HttpServletResponse để cập nhật cookie mới
     * @return Đối tượng chứa access token mới
     * @throws AppException nếu refresh token không hợp lệ hoặc đã hết hạn
     */
    @Transactional(readOnly = true)
    public AuthTokenResponse refresh(HttpServletRequest request, HttpServletResponse response) {
        String rawToken = cookieUtil.getRefreshToken(request);
        if (rawToken == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }

        String hashed = sha256(rawToken);

        // Tìm userId sở hữu refresh token này
        // Định dạng key: refresh:{userId}:{hash}
        // Tìm bằng cursor — với volume thấp thì scan là đủ, Phase 2 sẽ tối ưu sau
        String keyPattern = REFRESH_KEY_PREFIX + "*:" + hashed;
        var matchingKeys = redisTemplate.keys(keyPattern);

        if (matchingKeys == null || matchingKeys.isEmpty()) {
            cookieUtil.clearRefreshCookie(response);
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }

        String key = matchingKeys.iterator().next();
        // key = "refresh:{userId}:{hash}" → tách userId
        String[] parts = key.split(":");
        UUID userId = UUID.fromString(parts[1]);

        User user = userRepository.findByEmailWithRoles(userRepository.findById(userId)
                        .map(User::getEmail)
                        .orElseThrow(() -> new AppException(ErrorCode.UNAUTHORIZED))
        ).orElseThrow(() -> new AppException(ErrorCode.UNAUTHORIZED));

        // Xoay vòng: xoá refresh token cũ, phát hành refresh token mới
        redisTemplate.delete(key);
        String newAccessToken = jwtUtil.generateAccessToken(user);
        issueRefreshToken(user.getUserId(), response);

        return AuthTokenResponse.accessOnly(newAccessToken);
    }

    /**
     * Tạo và lưu refresh token vào Redis, đồng thời thiết lập cookie.
     *
     * @param userId ID của người dùng
     * @param response Đối tượng HttpServletResponse để thêm cookie
     */
    private void issueRefreshToken(UUID userId, HttpServletResponse response) {
        String rawToken = UUID.randomUUID().toString();
        String hashed = sha256(rawToken);
        long ttlSeconds = jwtUtil.getRefreshTokenTtl();

        redisTemplate.opsForValue().set(
                REFRESH_KEY_PREFIX + userId + ":" + hashed,
                "1",
                ttlSeconds,
                TimeUnit.SECONDS
        );

        cookieUtil.addRefreshCookie(response, rawToken, ttlSeconds);
    }

    /**
     * Mã hóa chuỗi đầu vào sử dụng thuật toán SHA-256.
     *
     * @param input Chuỗi cần mã hóa
     * @return Chuỗi đã được mã hóa dưới dạng Hex
     * @throws AppException nếu hệ thống không hỗ trợ thuật toán SHA-256
     */
    private String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new AppException(ErrorCode.INTERNAL);
        }
    }
}
