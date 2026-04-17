package com.n4marco.omotickbsserver.cinema.messaging;

import java.util.UUID;

/**
 * Spring Application Event phát ra sau khi Cinema KYB bị từ chối.
 * Được xử lý bởi {@link CinemaKybNotificationPublisher} SAU KHI transaction commit thành công,
 * đảm bảo RabbitMQ message chỉ được gửi khi DB đã thực sự ghi nhận.
 */
public record CinemaKybRejectedEvent(
        UUID cinemaId,
        String cinemaName,
        String ownerEmail,
        String reason
) {}
