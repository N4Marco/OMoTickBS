package com.n4marco.omotickbsserver.security.filter;

import com.n4marco.omotickbsserver.security.jwt.JwtUtil;
import com.n4marco.omotickbsserver.shared.response.ApiResponse;
import com.n4marco.omotickbsserver.user.entity.User;
import com.n4marco.omotickbsserver.user.repository.UserRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.UUID;

/**
 * Kiểm tra Bearer JWT từ header Authorization.
 * Luồng: parse → xác thực HSA → kiểm tra blacklist Redis → set SecurityContext.
 */
@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String BLACKLIST_KEY_PREFIX = "blacklist:";

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws IOException {
        try {
            String token = extractBearerToken(request);

            if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                Claims claims = jwtUtil.validateToken(token);

                if (claims != null && !isBlacklisted(jwtUtil.getJti(claims))) {
                    String userIdStr = claims.getSubject();

                    try {
                        User user = userRepository.findByEmailWithRoles(getEmailFromClaims(claims))
                                .orElse(null);

                        if (user == null) {
                            // fallback: load by UUID if email claim unavailable
                            user = userRepository.findById(UUID.fromString(userIdStr)).orElse(null);
                        }

                        if (user != null && user.isEnabled()) {
                            UsernamePasswordAuthenticationToken auth =
                                    new UsernamePasswordAuthenticationToken(user, claims, user.getAuthorities());
                            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                            SecurityContextHolder.getContext().setAuthentication(auth);
                        }
                    } catch (IllegalArgumentException ignored) {
                        // Invalid UUID in subject — skip setting auth, proceed as anonymous
                    }
                }
            }

            filterChain.doFilter(request, response);
        } catch (ExpiredJwtException e) {
            writeErrorResponse(response, "TOKEN_EXPIRED", "Access token đã hết hạn.");
        } catch (JwtException e) {
            writeErrorResponse(response, "TOKEN_INVALID", "Access token không hợp lệ.");
        } catch (Exception e) {
            writeErrorResponse(response, "AUTH_ERROR", "Lỗi xác thực, vui lòng thử lại.");
        }
    }

    // ─── Helper/Hàm tiện ích ─────────────────────────────────────────────────

    /**
     * Lấy token Bearer từ header Authorization (nếu có).
     */
    private String extractBearerToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (StringUtils.hasText(header) && header.startsWith(BEARER_PREFIX)) {
            return header.substring(BEARER_PREFIX.length());
        }
        return null;
    }

    /**
     * Ghi response JSON 401 trực tiếp ra HttpServletResponse.
     */
    private void writeErrorResponse(HttpServletResponse response, String code, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), ApiResponse.failure(code, message));
    }

    /**
     * Kiểm tra access token (jti) có nằm trong blacklist không.
     */
    private boolean isBlacklisted(String jti) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(BLACKLIST_KEY_PREFIX + jti));
    }

    /**
     * Lấy email từ claims của JWT (nếu có).
     */
    private String getEmailFromClaims(Claims claims) {
        return claims.get("email", String.class);
    }
}
