package com.n4marco.omotickbsserver.notification.consumer;

import com.n4marco.omotickbsserver.brand.messaging.BrandNotificationMessage;
import com.n4marco.omotickbsserver.config.RabbitMQConfig;
import com.n4marco.omotickbsserver.notification.email.ResendEmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * RabbitMQ consumer cho queue {@value RabbitMQConfig#BRAND_NOTIFICATION_QUEUE}.
 *
 * <p>Nhận {@link BrandNotificationMessage} sau khi Admin duyệt hoặc từ chối Brand,
 * sau đó gửi email thông báo đến chủ sở hữu thương hiệu qua Resend.
 *
 * <p><b>Luồng xử lý:</b>
 * <ol>
 *   <li>Admin gọi {@code PATCH /admin/brands/{id}/approve} hoặc {@code /reject}</li>
 *   <li>{@code AdminBrandService} publish Spring Event sau khi transaction commit</li>
 *   <li>{@code BrandNotificationPublisher} gửi message lên {@value RabbitMQConfig#BRAND_EXCHANGE}</li>
 *   <li>Consumer này nhận message và gửi email qua Resend</li>
 * </ol>
 *
 * <p>Nếu Resend API thất bại, exception được log và nuốt lại để tránh message
 * bị requeue vô hạn (không có DLQ ở V1).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BrandNotificationConsumer {

    private final ResendEmailService emailService;

    @RabbitListener(queues = RabbitMQConfig.BRAND_NOTIFICATION_QUEUE)
    public void consume(BrandNotificationMessage message) {
        log.info("Received brand notification: brandId={} result={} to={}",
                message.brandId(), message.result(), message.ownerEmail());
        try {
            switch (message.result()) {
                case "approved" -> emailService.sendBrandApprovedEmail(message.ownerEmail());
                case "rejected" -> emailService.sendBrandRejectedEmail(message.ownerEmail(), message.reason());
                default -> log.warn("Unknown brand notification result='{}' for brandId={}",
                        message.result(), message.brandId());
            }
        } catch (Exception ex) {
            log.error("Failed to process brand notification for brandId={}: {}",
                    message.brandId(), ex.getMessage(), ex);
        }
    }
}
