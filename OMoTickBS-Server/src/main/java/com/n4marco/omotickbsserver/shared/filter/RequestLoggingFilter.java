package com.n4marco.omotickbsserver.shared.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@Profile("dev")
public class RequestLoggingFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws IOException, ServletException
    {
        final String RESET  = "\u001B[0m";
        final String RED    = "\u001B[31m";    // 5xx — lỗi server
        final String YELLOW = "\u001B[33m";    // 4xx — lỗi client (404, 415, ...)
        final String GREEN  = "\u001B[32m";    // POST / PUT thành công
        final String BLUE   = "\u001B[34m";    // GET thành công
        final String PURPLE = "\u001B[35m";    // PATCH / DELETE thành công
        final String CYAN   = "\u001B[36m";    // method label cho 4xx

        long startTime = System.currentTimeMillis();

        try {
            filterChain.doFilter(request, response);
        } finally {
            long duration = System.currentTimeMillis() - startTime;

            String method = request.getMethod();
            int status = response.getStatus();
            String uri = request.getRequestURI();

            String methodColor;
            if (status >= 500) {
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
            String statusColor = status >= 500 ? RED : (status >= 400 ? YELLOW : RESET);
            sb.append(" ").append(statusColor).append(status).append(RESET);
            sb.append(String.format(" | %3d ms | %s", duration, uri));

            if (status >= 500) {
                String errorMsg = resolveErrorMessage(request);
                sb.append(RED).append(" | ").append(errorMsg).append(RESET);
                logger.error(sb.toString());
            } else if (status >= 400) {
                String errorMsg = resolveErrorMessage(request);
                sb.append(YELLOW);
                if (!errorMsg.isEmpty()) {
                    sb.append(" | ").append(errorMsg).append(RESET);
                }
                logger.warn(sb.toString());
            } else {
                logger.info(sb.toString());
            }
        }
    }

    /**
     * Đọc thông điệp lỗi từ request attributes được set khi xử lý exception trong globalExceptionHandler.
     */
    private String resolveErrorMessage(HttpServletRequest request) {
        Object msg = request.getAttribute("errorMessage");
        if (msg != null) return "Error: " + msg;

        return "";
    }
}
