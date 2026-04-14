package com.n4marco.omotickbsserver.shared.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Bind cấu hình {@code cloudinary.*} từ application.properties.
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "cloudinary")
public class CloudinaryProperties {

    /** Cloudinary cloud name. Inject qua {@code CLOUDINARY_CLOUD_NAME}. */
    private String cloudName;

    /** Cloudinary API key. Inject qua {@code CLOUDINARY_API_KEY}. */
    private String apiKey;

    /** Cloudinary API secret. Inject qua {@code CLOUDINARY_API_SECRET}. */
    private String apiSecret;
}
