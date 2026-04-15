package com.n4marco.omotickbsserver.brand.messaging;

import java.util.UUID;

/**
 * Spring Application Event phát ra sau khi Brand bị từ chối.
 * Được xử lý bởi {@link BrandNotificationPublisher} SAU KHI transaction commit thành công,
 * đảm bảo RabbitMQ message chỉ được gửi khi DB đã thực sự ghi nhận.
 */
public record BrandRejectedEvent(
        UUID brandId,
        String ownerEmail,
        String reason
) {}
