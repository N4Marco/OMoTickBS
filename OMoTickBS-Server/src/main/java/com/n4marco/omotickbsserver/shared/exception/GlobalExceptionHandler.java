package com.n4marco.omotickbsserver.shared.exception;

import com.n4marco.omotickbsserver.shared.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request
    ) {
        return buildErrorResponse(
                request,
                HttpStatus.BAD_REQUEST,
                ErrorCode.VALIDATION.name(),
                buildDiagnosticMessage(ex)
        );
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleConstraintViolation(
            ConstraintViolationException ex,
            HttpServletRequest request
    ) {
        return buildErrorResponse(
                request,
                HttpStatus.BAD_REQUEST,
                ErrorCode.VALIDATION.name(),
                buildDiagnosticMessage(ex)
        );
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuthentication(
            AuthenticationException ex,
            HttpServletRequest request
    ) {
        return buildErrorResponse(
                request,
                HttpStatus.UNAUTHORIZED,
                ErrorCode.UNAUTHORIZED.name(),
                buildDiagnosticMessage(ex)
        );
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return buildErrorResponse(
                request,
                HttpStatus.FORBIDDEN,
                ErrorCode.FORBIDDEN.name(),
                buildDiagnosticMessage(ex)
        );
    }

    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
    public ResponseEntity<ApiResponse<Void>> handleNotFound(Exception ex, HttpServletRequest request) {
        return buildErrorResponse(
                request,
                HttpStatus.NOT_FOUND,
                ErrorCode.NOT_FOUND.name(),
                buildDiagnosticMessage(ex)
        );
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodNotSupported(
            HttpRequestMethodNotSupportedException ex,
            HttpServletRequest request
    ) {
        return buildErrorResponse(
                request,
                HttpStatus.METHOD_NOT_ALLOWED,
                ErrorCode.METHOD_NOT_ALLOWED.name(),
                buildDiagnosticMessage(ex)
        );
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnsupportedMediaType(
            HttpMediaTypeNotSupportedException ex,
            HttpServletRequest request
    ) {
        return buildErrorResponse(
                request,
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                ErrorCode.UNSUPPORTED_MEDIA_TYPE.name(),
                buildDiagnosticMessage(ex)
        );
    }

    @ExceptionHandler(AppException.class)
    public ResponseEntity<ApiResponse<Void>> handleAppException(AppException ex, HttpServletRequest request) {
        return buildErrorResponseWithParams(
                request,
                ex.getErrorCode().getHttpStatus(),
                ex.getErrorCode().getCode(),
                buildDiagnosticMessage(ex),
                ex.getParams()
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneric(Exception ex, HttpServletRequest request) {
        return buildErrorResponse(
                request,
                HttpStatus.INTERNAL_SERVER_ERROR,
                ErrorCode.INTERNAL.name(),
                buildDiagnosticMessage(ex)
        );
    }

    private ResponseEntity<ApiResponse<Void>> buildErrorResponse(
            HttpServletRequest request,
            HttpStatus status,
            String code,
            String logMessage
    ) {
        return buildErrorResponseWithParams(request, status, code, logMessage, null);
    }

    private ResponseEntity<ApiResponse<Void>> buildErrorResponseWithParams(
            HttpServletRequest request,
            HttpStatus status,
            String code,
            String logMessage,
            Map<String, Object> params
    ) {
        request.setAttribute("errorMessage", logMessage);
        return ResponseEntity.status(status).body(ApiResponse.failure(code, params));
    }

    /**
     * Tìm vị trí gốc (class.method:line) từ stack trace của exception.
     * Bỏ qua các frame thuộc Spring/JDK framework để hiển thị frame ứng dụng đầu tiên.
     */
    private String buildDiagnosticMessage(Throwable ex) {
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
}
