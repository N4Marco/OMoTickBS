package com.n4marco.omotickbsserver.shared.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Bind cấu hình {@code jwt.*} từ application.properties.
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "jwt")
public class JwtProperties {

    /**
     * HMAC-SHA256 secret cho access token (Base64-encoded, tối thiểu 32 bytes sau decode).
     * Inject qua biến môi trường {@code JWT_ACCESS_TOKEN_SECRET}.
     */
    private String accessTokenSecret;

    /** Thời hạn access token tính bằng milliseconds (ví dụ: 900000 = 15 phút). */
    private long accessTokenExpirationMs;

    /** Thời hạn refresh token tính bằng milliseconds (ví dụ: 604800000 = 7 ngày). */
    private long refreshTokenExpirationMs;
}
