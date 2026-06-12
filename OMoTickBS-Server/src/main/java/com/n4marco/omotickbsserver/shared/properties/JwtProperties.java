package com.n4marco.omotickbsserver.shared.properties;

import jakarta.annotation.Nonnull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "jwt")
public class JwtProperties {

    /**
     * Base64-encoded, tối thiểu 32 bytes sau decode.
     */
    @Nonnull
    private String accessTokenSecret;

    /**
     * Thời hạn access token tính bằng milliseconds (ví dụ: 900000 = 15 phút).
     */
    @Nonnull
    private Long accessTokenExpirationMs;

    /**
     * Thời hạn refresh token tính bằng milliseconds (ví dụ: 604800000 = 7 ngày).
     */
    @Nonnull
    private Long refreshTokenExpirationMs;
}
