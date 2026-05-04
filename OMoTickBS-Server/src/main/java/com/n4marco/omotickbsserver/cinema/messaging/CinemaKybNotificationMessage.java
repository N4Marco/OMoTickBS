package com.n4marco.omotickbsserver.cinema.messaging;

import java.util.UUID;

/**
 * Payload gửi lên RabbitMQ khi Cinema KYB được duyệt hoặc từ chối.
 *
 * <p>Fields:
 * <ul>
 *   <li>{@code cinemaId} — ID cinema liên quan</li>
 *   <li>{@code cinemaName} — tên rạp để hiển thị trong email</li>
 *   <li>{@code ownerEmail} — email Brand Admin cần nhận thông báo</li>
 *   <li>{@code result} — {@code "approved"} hoặc {@code "rejected"}</li>
 *   <li>{@code reason} — lý do từ chối (NULL khi approved)</li>
 * </ul>
 *
 * Consumer: BE-030 (NotificationWorker → Resend).
 */
public record CinemaKybNotificationMessage(
        UUID cinemaId,
        String cinemaName,
        String ownerEmail,
        String result,
        String reason
) {}
