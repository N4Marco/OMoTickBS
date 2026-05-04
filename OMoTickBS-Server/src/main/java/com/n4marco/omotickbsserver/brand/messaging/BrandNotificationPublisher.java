package com.n4marco.omotickbsserver.brand.messaging;

import com.n4marco.omotickbsserver.config.RabbitMQConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Lắng nghe Spring Application Events liên quan đến Brand và publish message lên RabbitMQ
 * SAU KHI transaction DB commit thành công (phase = AFTER_COMMIT).
 *
 * <p>Pattern này đảm bảo: nếu DB commit thất bại, message sẽ không bao giờ được gửi.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BrandNotificationPublisher {

    private final RabbitTemplate rabbitTemplate;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBrandApproved(BrandApprovedEvent event) {
        BrandNotificationMessage message = new BrandNotificationMessage(
                event.brandId(),
                event.ownerEmail(),
                "approved",
                null
        );
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.BRAND_EXCHANGE,
                    RabbitMQConfig.BRAND_NOTIFICATION_ROUTING_KEY,
                    message
            );
            log.info("Đã publish brand.approved message cho brandId={}", event.brandId());
        } catch (Exception ex) {
            // Log lỗi nhưng không ném ra — transaction DB đã commit thành công.
            // Consumer BE-030 sẽ bị miss notification này, nhưng không roll back dữ liệu.
            log.error("Không thể publish brand.approved message cho brandId={}: {}",
                    event.brandId(), ex.getMessage(), ex);
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBrandRejected(BrandRejectedEvent event) {
        BrandNotificationMessage message = new BrandNotificationMessage(
                event.brandId(),
                event.ownerEmail(),
                "rejected",
                event.reason()
        );
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.BRAND_EXCHANGE,
                    RabbitMQConfig.BRAND_NOTIFICATION_ROUTING_KEY,
                    message
            );
            log.info("Đã publish brand.rejected message cho brandId={}", event.brandId());
        } catch (Exception ex) {
            log.error("Không thể publish brand.rejected message cho brandId={}: {}",
                    event.brandId(), ex.getMessage(), ex);
        }
    }
}
