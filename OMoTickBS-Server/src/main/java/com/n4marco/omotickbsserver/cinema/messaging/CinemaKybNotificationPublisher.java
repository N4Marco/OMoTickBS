package com.n4marco.omotickbsserver.cinema.messaging;

import com.n4marco.omotickbsserver.config.RabbitMQConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Lắng nghe Spring Application Events liên quan đến Cinema KYB và publish message lên RabbitMQ
 * SAU KHI transaction DB commit thành công (phase = AFTER_COMMIT).
 *
 * <p>Pattern này đảm bảo: nếu DB commit thất bại, message sẽ không bao giờ được gửi.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CinemaKybNotificationPublisher {

    private final RabbitTemplate rabbitTemplate;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCinemaKybApproved(CinemaKybApprovedEvent event) {
        CinemaKybNotificationMessage message = new CinemaKybNotificationMessage(
                event.cinemaId(),
                event.cinemaName(),
                event.ownerEmail(),
                "approved",
                null
        );
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.CINEMA_KYB_EXCHANGE,
                    RabbitMQConfig.CINEMA_KYB_NOTIFICATION_ROUTING_KEY,
                    message
            );
            log.info("Đã publish cinema.kyb.approved message cho cinemaId={}", event.cinemaId());
        } catch (Exception ex) {
            log.error("Không thể publish cinema.kyb.approved message cho cinemaId={}: {}",
                    event.cinemaId(), ex.getMessage(), ex);
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCinemaKybRejected(CinemaKybRejectedEvent event) {
        CinemaKybNotificationMessage message = new CinemaKybNotificationMessage(
                event.cinemaId(),
                event.cinemaName(),
                event.ownerEmail(),
                "rejected",
                event.reason()
        );
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.CINEMA_KYB_EXCHANGE,
                    RabbitMQConfig.CINEMA_KYB_NOTIFICATION_ROUTING_KEY,
                    message
            );
            log.info("Đã publish cinema.kyb.rejected message cho cinemaId={}", event.cinemaId());
        } catch (Exception ex) {
            log.error("Không thể publish cinema.kyb.rejected message cho cinemaId={}: {}",
                    event.cinemaId(), ex.getMessage(), ex);
        }
    }
}
