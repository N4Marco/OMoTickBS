package com.n4marco.omotickbsserver.brand.messaging;

import java.util.UUID;

/**
 * Payload gửi lên RabbitMQ khi Brand được duyệt hoặc từ chối.
 *
 * <p>Fields:
 * <ul>
 *   <li>{@code brandId} — ID brand liên quan</li>
 *   <li>{@code ownerEmail} — email của đối tác cần nhận thông báo</li>
 *   <li>{@code result} — {@code "approved"} hoặc {@code "rejected"}</li>
 *   <li>{@code reason} — lý do từ chối (NULL khi approved)</li>
 * </ul>
 *
 * Consumer: BE-030 (NotificationWorker → Resend).
 */
public record BrandNotificationMessage(
        UUID brandId,
        String ownerEmail,
        String result,
        String reason
) {}
