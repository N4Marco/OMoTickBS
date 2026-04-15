package com.n4marco.omotickbsserver.brand.messaging;

import java.util.UUID;

/**
 * Spring Application Event phát ra sau khi Brand được duyệt.
 * Được xử lý bởi {@link BrandNotificationPublisher} SAU KHI transaction commit thành công,
 * đảm bảo RabbitMQ message chỉ được gửi khi DB đã thực sự ghi nhận.
 */
public record BrandApprovedEvent(
        UUID brandId,
        String ownerEmail
) {}
