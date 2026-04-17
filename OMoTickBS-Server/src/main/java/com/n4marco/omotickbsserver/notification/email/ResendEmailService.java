package com.n4marco.omotickbsserver.notification.email;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.Map;

/**
 * Gửi email transactional qua Resend REST API.
 *
 * <p>Được inject vào consumers (BE-030) để gửi thông báo duyệt/từ chối Brand và Cinema KYB.
 */
@Slf4j
@Service
public class ResendEmailService {

    private static final String RESEND_API_URL = "https://api.resend.com/emails";

    private final WebClient webClient;
    private final String fromEmail;

    public ResendEmailService(
            WebClient.Builder webClientBuilder,
            @Value("${resend.api-key}") String apiKey,
            @Value("${resend.from-email}") String fromEmail
    ) {
        this.fromEmail = fromEmail;
        this.webClient = webClientBuilder
                .baseUrl(RESEND_API_URL)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    // ─── Brand Notifications ──────────────────────────────────────────────────

    public void sendBrandApprovedEmail(String toEmail) {
        String subject = "Hồ sơ thương hiệu của bạn đã được duyệt!";
        String html = """
                <div style="font-family:sans-serif;max-width:560px;margin:0 auto">
                  <h2 style="color:#16a34a">🎉 Chúc mừng! Hồ sơ thương hiệu đã được duyệt</h2>
                  <p>Hồ sơ đăng ký thương hiệu của bạn đã được <strong>phê duyệt</strong> thành công.</p>
                  <p>Bạn có thể đăng nhập và bắt đầu quản lý rạp chiếu phim của mình ngay bây giờ.</p>
                  <hr style="border:none;border-top:1px solid #e5e7eb;margin:24px 0"/>
                  <p style="color:#6b7280;font-size:12px">OMoTickBS — Hệ thống quản lý rạp chiếu phim</p>
                </div>
                """;
        send(toEmail, subject, html);
    }

    public void sendBrandRejectedEmail(String toEmail, String reason) {
        String subject = "Hồ sơ thương hiệu của bạn chưa được duyệt";
        String safeReason = (reason != null && !reason.isBlank()) ? reason : "Vui lòng liên hệ bộ phận hỗ trợ để biết thêm chi tiết.";
        String html = """
                <div style="font-family:sans-serif;max-width:560px;margin:0 auto">
                  <h2 style="color:#dc2626">Hồ sơ thương hiệu chưa được duyệt</h2>
                  <p>Rất tiếc, hồ sơ đăng ký thương hiệu của bạn <strong>không được phê duyệt</strong>.</p>
                  <p><strong>Lý do:</strong> %s</p>
                  <p>Bạn có thể bổ sung hồ sơ và gửi lại yêu cầu xét duyệt.</p>
                  <hr style="border:none;border-top:1px solid #e5e7eb;margin:24px 0"/>
                  <p style="color:#6b7280;font-size:12px">OMoTickBS — Hệ thống quản lý rạp chiếu phim</p>
                </div>
                """.formatted(safeReason);
        send(toEmail, subject, html);
    }

    // ─── Cinema KYB Notifications ─────────────────────────────────────────────

    public void sendCinemaKybApprovedEmail(String toEmail, String cinemaName) {
        String subject = "Hồ sơ KYB rạp \"%s\" đã được duyệt!".formatted(cinemaName);
        String html = """
                <div style="font-family:sans-serif;max-width:560px;margin:0 auto">
                  <h2 style="color:#16a34a">🎉 Hồ sơ KYB rạp được duyệt</h2>
                  <p>Hồ sơ pháp lý (KYB) của rạp <strong>%s</strong> đã được <strong>phê duyệt</strong> thành công.</p>
                  <p>Rạp của bạn đã sẵn sàng hoạt động trên hệ thống.</p>
                  <hr style="border:none;border-top:1px solid #e5e7eb;margin:24px 0"/>
                  <p style="color:#6b7280;font-size:12px">OMoTickBS — Hệ thống quản lý rạp chiếu phim</p>
                </div>
                """.formatted(cinemaName);
        send(toEmail, subject, html);
    }

    public void sendCinemaKybRejectedEmail(String toEmail, String cinemaName, String reason) {
        String subject = "Hồ sơ KYB rạp \"%s\" chưa được duyệt".formatted(cinemaName);
        String safeReason = (reason != null && !reason.isBlank()) ? reason : "Vui lòng liên hệ bộ phận hỗ trợ để biết thêm chi tiết.";
        String html = """
                <div style="font-family:sans-serif;max-width:560px;margin:0 auto">
                  <h2 style="color:#dc2626">Hồ sơ KYB rạp chưa được duyệt</h2>
                  <p>Hồ sơ pháp lý (KYB) của rạp <strong>%s</strong> <strong>không được phê duyệt</strong>.</p>
                  <p><strong>Lý do:</strong> %s</p>
                  <p>Vui lòng cập nhật hồ sơ và gửi lại để được xét duyệt.</p>
                  <hr style="border:none;border-top:1px solid #e5e7eb;margin:24px 0"/>
                  <p style="color:#6b7280;font-size:12px">OMoTickBS — Hệ thống quản lý rạp chiếu phim</p>
                </div>
                """.formatted(cinemaName, safeReason);
        send(toEmail, subject, html);
    }

    // ─── Internal ─────────────────────────────────────────────────────────────

    private void send(String toEmail, String subject, String html) {
        Map<String, Object> body = Map.of(
                "from", fromEmail,
                "to", List.of(toEmail),
                "subject", subject,
                "html", html
        );
        try {
            webClient.post()
                    .bodyValue(body)
                    .retrieve()
                    .toBodilessEntity()
                    .block();
            log.info("Email sent via Resend to={} subject=\"{}\"", toEmail, subject);
        } catch (Exception ex) {
            log.error("Failed to send email via Resend to={} subject=\"{}\": {}",
                    toEmail, subject, ex.getMessage(), ex);
            throw ex;
        }
    }
}
