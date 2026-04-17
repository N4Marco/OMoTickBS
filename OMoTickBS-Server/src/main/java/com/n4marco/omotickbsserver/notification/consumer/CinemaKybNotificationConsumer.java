package com.n4marco.omotickbsserver.notification.consumer;

import com.n4marco.omotickbsserver.cinema.messaging.CinemaKybNotificationMessage;
import com.n4marco.omotickbsserver.config.RabbitMQConfig;
import com.n4marco.omotickbsserver.notification.email.ResendEmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * RabbitMQ consumer cho queue {@value RabbitMQConfig#CINEMA_KYB_NOTIFICATION_QUEUE}.
 *
 * <p>Nhận {@link CinemaKybNotificationMessage} sau khi Admin duyệt hoặc từ chối KYB Cinema,
 * sau đó gửi email thông báo đến Brand Admin qua Resend.
 *
 * <p><b>Luồng xử lý:</b>
 * <ol>
 *   <li>Admin gọi {@code PATCH /admin/kyb/{id}/approve} hoặc {@code /reject}</li>
 *   <li>{@code AdminCinemaKybService} publish Spring Event sau khi transaction commit</li>
 *   <li>{@code CinemaKybNotificationPublisher} gửi message lên {@value RabbitMQConfig#CINEMA_KYB_EXCHANGE}</li>
 *   <li>Consumer này nhận message và gửi email qua Resend</li>
 * </ol>
 *
 * <p>Nếu Resend API thất bại, exception được log và nuốt lại để tránh message
 * bị requeue vô hạn (không có DLQ ở V1).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CinemaKybNotificationConsumer {

    private final ResendEmailService emailService;

    @RabbitListener(queues = RabbitMQConfig.CINEMA_KYB_NOTIFICATION_QUEUE)
    public void consume(CinemaKybNotificationMessage message) {
        log.info("Received cinema KYB notification: cinemaId={} result={} to={}",
                message.cinemaId(), message.result(), message.ownerEmail());
        try {
            switch (message.result()) {
                case "approved" -> emailService.sendCinemaKybApprovedEmail(
                        message.ownerEmail(), message.cinemaName());
                case "rejected" -> emailService.sendCinemaKybRejectedEmail(
                        message.ownerEmail(), message.cinemaName(), message.reason());
                default -> log.warn("Unknown cinema KYB notification result='{}' for cinemaId={}",
                        message.result(), message.cinemaId());
            }
        } catch (Exception ex) {
            log.error("Failed to process cinema KYB notification for cinemaId={}: {}",
                    message.cinemaId(), ex.getMessage(), ex);
        }
    }
}
