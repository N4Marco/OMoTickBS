package com.n4marco.omotickbsserver.security.jwt;

import com.n4marco.omotickbsserver.shared.properties.JwtProperties;
import com.n4marco.omotickbsserver.user.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.io.DecodingException;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.UUID;

/**
 * Creates and validates HS256 JWT access tokens.
 * Refresh tokens are opaque UUID values managed separately in Redis.
 */
@Slf4j
@Component
public class JwtUtil {

    private final JwtProperties props;
    SecretKey secretKey;

    public JwtUtil(JwtProperties props) {
        this.props = props;
    }

    /**
     * Initializes the HMAC secret key from a Base64-encoded config value.
     * Package-private so unit tests can call it without a Spring context.
     */
    @PostConstruct
    void initKey() {
        String secret = props.getAccessTokenSecret();
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "Missing JWT_ACCESS_TOKEN_SECRET. Expected a Base64-encoded secret with at least 32 bytes after decoding.");
        }

        try {
            this.secretKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        } catch (DecodingException | IllegalArgumentException e) {
            throw new IllegalStateException(
                    "Invalid JWT_ACCESS_TOKEN_SECRET. Expected a valid Base64-encoded secret with at least 32 bytes after decoding.",
                    e);
        }

        log.info("JWT HS256 secret key initialized.");
    }

    /**
     * Generates a short-lived HS256 access token for the user.
     * Claims: sub=userId, role=primaryRole, email, jti=UUID.
     */
    public String generateAccessToken(User user) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + props.getAccessTokenExpirationMs());

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(user.getUserId().toString())
                .claim("role", user.getPrimaryRole())
                .claim("email", user.getEmail())
                .issuedAt(now)
                .expiration(expiry)
                .signWith(secretKey, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * Parses and validates a JWT, returning claims when valid.
     */
    public Claims validateToken(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * Returns claims for a valid token or null when token validation fails.
     */
    public Claims tryValidateToken(String token) {
        try {
            return validateToken(token);
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("Invalid JWT token: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Returns the JWT ID claim.
     */
    public String getJti(Claims claims) {
        return claims.getId();
    }

    /**
     * Returns the remaining token lifetime in seconds.
     */
    public long getRemainingTtlSeconds(Claims claims) {
        long expiryMs = claims.getExpiration().getTime();
        long nowMs = System.currentTimeMillis();
        long remaining = (expiryMs - nowMs) / 1000;
        return Math.max(0, remaining);
    }
}
