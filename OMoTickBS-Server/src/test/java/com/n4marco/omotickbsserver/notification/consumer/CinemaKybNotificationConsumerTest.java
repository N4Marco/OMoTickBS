package com.n4marco.omotickbsserver.notification.consumer;

import com.n4marco.omotickbsserver.cinema.messaging.CinemaKybNotificationMessage;
import com.n4marco.omotickbsserver.notification.email.ResendEmailService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.mockito.Mockito.*;

/**
 * Unit tests cho {@link CinemaKybNotificationConsumer}.
 * Kiểm tra rằng consumer gọi đúng method của EmailService dựa trên trường {@code result}.
 */
@ExtendWith(MockitoExtension.class)
class CinemaKybNotificationConsumerTest {

    @Mock
    private ResendEmailService emailService;

    @InjectMocks
    private CinemaKybNotificationConsumer consumer;

    @Nested
    @DisplayName("consume — approved")
    class WhenApproved {

        @Test
        @DisplayName("gọi sendCinemaKybApprovedEmail với đúng ownerEmail và cinemaName")
        void shouldCallApprovedEmail() {
            UUID cinemaId = UUID.randomUUID();
            CinemaKybNotificationMessage message = new CinemaKybNotificationMessage(
                    cinemaId, "CGV Vincom", "brandadmin@test.com", "approved", null);

            consumer.consume(message);

            verify(emailService).sendCinemaKybApprovedEmail("brandadmin@test.com", "CGV Vincom");
            verifyNoMoreInteractions(emailService);
        }
    }

    @Nested
    @DisplayName("consume — rejected")
    class WhenRejected {

        @Test
        @DisplayName("gọi sendCinemaKybRejectedEmail với đúng ownerEmail, cinemaName và reason")
        void shouldCallRejectedEmail() {
            UUID cinemaId = UUID.randomUUID();
            CinemaKybNotificationMessage message = new CinemaKybNotificationMessage(
                    cinemaId, "CGV Vincom", "brandadmin@test.com", "rejected", "Địa chỉ không hợp lệ");

            consumer.consume(message);

            verify(emailService).sendCinemaKybRejectedEmail(
                    "brandadmin@test.com", "CGV Vincom", "Địa chỉ không hợp lệ");
            verifyNoMoreInteractions(emailService);
        }

        @Test
        @DisplayName("reason là null → vẫn gọi sendCinemaKybRejectedEmail với null reason")
        void shouldCallRejectedEmailWithNullReason() {
            UUID cinemaId = UUID.randomUUID();
            CinemaKybNotificationMessage message = new CinemaKybNotificationMessage(
                    cinemaId, "CGV Vincom", "brandadmin@test.com", "rejected", null);

            consumer.consume(message);

            verify(emailService).sendCinemaKybRejectedEmail("brandadmin@test.com", "CGV Vincom", null);
        }
    }

    @Nested
    @DisplayName("consume — unknown result")
    class WhenUnknownResult {

        @Test
        @DisplayName("result không hợp lệ → không gọi email, không throw exception")
        void shouldNotCallEmailAndNotThrow() {
            UUID cinemaId = UUID.randomUUID();
            CinemaKybNotificationMessage message = new CinemaKybNotificationMessage(
                    cinemaId, "CGV Vincom", "brandadmin@test.com", "unknown_result", null);

            consumer.consume(message);

            verifyNoInteractions(emailService);
        }
    }

    @Nested
    @DisplayName("consume — email service throws exception")
    class WhenEmailFails {

        @Test
        @DisplayName("Resend thất bại → exception bị nuốt, không propagate ra ngoài")
        void shouldNotPropagateExceptionWhenEmailFails() {
            UUID cinemaId = UUID.randomUUID();
            CinemaKybNotificationMessage message = new CinemaKybNotificationMessage(
                    cinemaId, "CGV Vincom", "brandadmin@test.com", "approved", null);

            doThrow(new RuntimeException("Resend API error")).when(emailService)
                    .sendCinemaKybApprovedEmail(any(), any());

            // không throw ra ngoài
            consumer.consume(message);

            verify(emailService).sendCinemaKybApprovedEmail("brandadmin@test.com", "CGV Vincom");
        }
    }
}
