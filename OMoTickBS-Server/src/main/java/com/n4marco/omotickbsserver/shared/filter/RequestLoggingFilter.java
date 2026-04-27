package com.n4marco.omotickbsserver.shared.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLoggingFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        final String RESET  = "\u001B[0m";
        final String RED    = "\u001B[31m";    // 5xx — lỗi server
        final String YELLOW = "\u001B[33m";    // 4xx — lỗi client (404, 415, ...)
        final String GREEN  = "\u001B[32m";    // POST / PUT thành công
        final String BLUE   = "\u001B[34m";    // GET thành công
        final String PURPLE = "\u001B[35m";    // PATCH / DELETE thành công
        final String CYAN   = "\u001B[36m";    // method label cho 4xx

        long startTime = System.currentTimeMillis();
        Throwable thrown = null;

        try {
            filterChain.doFilter(request, response);
        } catch (Exception ex) {
            thrown = ex;
            throw ex;
        } finally {
            long duration = System.currentTimeMillis() - startTime;

            String method = request.getMethod();
            int status = response.getStatus();
            String uri = request.getRequestURI();

            String methodColor;
            if (thrown != null || status >= 500) {
                methodColor = RED;
            } else if (status >= 400) {
                methodColor = CYAN;
            } else {
                methodColor = switch (method) {
                    case "GET" -> BLUE;
                    case "POST", "PUT" -> GREEN;
                    case "PATCH", "DELETE" -> PURPLE;
                    default -> RESET;
                };
            }

            StringBuilder sb = new StringBuilder();
            sb.append(methodColor).append(String.format("%-7s", method)).append(RESET);

            // Status number: màu đỏ nếu 5xx, vàng nếu 4xx
            String statusColor = (thrown != null || status >= 500) ? RED : (status >= 400 ? YELLOW : RESET);
            sb.append(" ").append(statusColor).append(status).append(RESET);
            sb.append(String.format(" | %3d ms | %s", duration, uri));

            if (thrown != null) {
                // Exception chưa được Spring xử lý thành HTTP response — log kèm vị trí gốc
                String location = findOriginLocation(thrown);
                sb.append(RED)
                  .append(" | Exception: ").append(thrown.getClass().getSimpleName())
                  .append(": ").append(thrown.getMessage())
                  .append(" | at ").append(location)
                  .append(RESET);
                logger.error(sb.toString());
            } else if (status >= 500) {
                // Lỗi server — được ExceptionHandler xử lý nhưng vẫn là lỗi nghiêm trọng
                String errorMsg = resolveErrorMessage(request, null);
                String location = resolveErrorLocation(request);
                sb.append(RED).append(" | ").append(errorMsg);
                if (location != null) sb.append(" | at ").append(location);
                sb.append(RESET);
                logger.error(sb.toString());
            } else if (status >= 400) {
                // Lỗi client (404, 415, 401, 403...) — log ở mức WARN
                String errorMsg = resolveErrorMessage(request, null);
                sb.append(YELLOW).append(" | ").append(errorMsg).append(RESET);
                logger.warn(sb.toString());
            } else {
                logger.info(sb.toString());
            }
        }
    }

    /**
     * Tìm vị trí gốc (class.method:line) từ stack trace của exception.
     * Bỏ qua các frame thuộc Spring/JDK framework để hiển thị frame ứng dụng đầu tiên.
     */
    private String findOriginLocation(Throwable ex) {
        // Lấy root cause nếu có
        Throwable root = ex;
        while (root.getCause() != null) {
            root = root.getCause();
        }
        StackTraceElement[] frames = root.getStackTrace();
        for (StackTraceElement frame : frames) {
            String cls = frame.getClassName();
            // Ưu tiên frame thuộc code ứng dụng
            if (cls.startsWith("com.n4marco")) {
                return cls + "." + frame.getMethodName() + ":" + frame.getLineNumber();
            }
        }
        // Fallback: frame đầu tiên trong stack
        if (frames.length > 0) {
            StackTraceElement first = frames[0];
            return first.getClassName() + "." + first.getMethodName() + ":" + first.getLineNumber();
        }
        return "unknown";
    }

    /**
     * Đọc thông điệp lỗi từ request attributes được Spring đặt vào khi xử lý exception.
     */
    private String resolveErrorMessage(HttpServletRequest request, Throwable thrown) {
        // Attribute đặt bởi ExceptionHandlerFilter hoặc ErrorController
        Object msg = request.getAttribute("errorMessage");
        if (msg != null) return "Error: " + msg;

        // Attribute chuẩn của Servlet spec khi forward đến /error
        Object servletMsg = request.getAttribute("javax.servlet.error.message");
        if (servletMsg != null && !servletMsg.toString().isBlank()) return "Error: " + servletMsg;

        Throwable ex = (Throwable) request.getAttribute("jakarta.servlet.error.exception");
        if (ex != null) return "Error: " + ex.getClass().getSimpleName() + ": " + ex.getMessage();

        return "Error: (no message — xem log phía dưới)";
    }

    /**
     * Đọc vị trí lỗi từ exception được Spring lưu trong request attributes.
     */
    private String resolveErrorLocation(HttpServletRequest request) {
        Throwable ex = (Throwable) request.getAttribute("jakarta.servlet.error.exception");
        if (ex == null) return null;
        return findOriginLocation(ex);
    }
}
