package com.n4marco.omotickbsserver.cinema.messaging;

import java.util.UUID;

/**
 * Spring Application Event phát ra sau khi Cinema KYB được duyệt.
 * Được xử lý bởi {@link CinemaKybNotificationPublisher} SAU KHI transaction commit thành công,
 * đảm bảo RabbitMQ message chỉ được gửi khi DB đã thực sự ghi nhận.
 */
public record CinemaKybApprovedEvent(
        UUID cinemaId,
        String cinemaName,
        String ownerEmail
) {}
