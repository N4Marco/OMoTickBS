package com.n4marco.omotickbsserver.shared.util;

import com.n4marco.omotickbsserver.shared.properties.JwtProperties;
import com.n4marco.omotickbsserver.user.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtUtil {

    private final JwtProperties props;
    SecretKey secretKey;

    public long getRefreshTokenTtl() {
        return props.getRefreshTokenExpirationMs();
    }

    /**
     * Nhận HMAC secret key từ Base64-encoded secret configs.
     */
    @PostConstruct
    void initKey() {
        String secret = props.getAccessTokenSecret();
        this.secretKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
    }

    /**
     * Sinh access token bằng HS256.
     */
    public String generateAccessToken(User user) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + props.getAccessTokenExpirationMs());

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(user.getUserId().toString())
                .claim("email", user.getEmail())
                .issuedAt(now)
                .expiration(expiry)
                .signWith(secretKey, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * Validate và parse JWT, trả claims nếu valid.
     */
    public Claims validateToken(String token) {
        return Jwts.parser()
            .verifyWith(secretKey)
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }

    /**
     * Trả về JWT ID trong claims.
     */
    public String getJti(Claims claims) {
        return claims.getId();
    }

    /**
     * Trả về thời gian còn lại của key, đơn vị seconds.
     */
    public long getRemainingTtlSeconds(Claims claims) {
        long expiryMs = claims.getExpiration().getTime();
        long nowMs = System.currentTimeMillis();
        long remaining = (expiryMs - nowMs) / 1000;
        return Math.max(0, remaining);
    }
}
