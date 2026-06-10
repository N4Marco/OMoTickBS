package com.n4marco.omotickbsserver.notification.service;

import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.exception.ErrorCode;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class EmailService {

    private final JavaMailSender mailSender;
    private final String fromEmail;

    public EmailService(
            JavaMailSender mailSender,
            @Value("${mail.from}") String fromEmail
    ) {
        this.mailSender = mailSender;
        this.fromEmail = fromEmail;
    }

    // ─── Brand Notifications ──────────────────────────────────────────────────

    /**
     * Gửi email thông báo hồ sơ thương hiệu đã được duyệt.
     *
     * @param toEmail Email người nhận
     */
    @Async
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

    /**
     * Gửi email thông báo hồ sơ thương hiệu bị từ chối.
     *
     * @param toEmail Email người nhận
     * @param reason  Lý do từ chối
     */
    @Async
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

    /**
     * Gửi email thông báo hồ sơ KYB rạp đã được duyệt.
     *
     * @param toEmail    Email người nhận
     * @param cinemaName Tên rạp chiếu phim
     */
    @Async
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

    /**
     * Gửi email thông báo hồ sơ KYB rạp bị từ chối.
     *
     * @param toEmail    Email người nhận
     * @param cinemaName Tên rạp chiếu phim
     * @param reason     Lý do từ chối
     */
    @Async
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

    /**
     * Gửi email qua JavaMailSender (SMTP).
     *
     * @param toEmail Email người nhận
     * @param subject Tiêu đề email
     * @param html    Nội dung email định dạng HTML
     */
    private void send(String toEmail, String subject, String html) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(message);
        } catch (Exception ex) {
            throw new AppException(ErrorCode.INTERNAL);
        }
    }
}
