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

import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("; "));
        return buildErrorResponse(request, HttpStatus.BAD_REQUEST, "ERR_VALIDATION", message, message, ex);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleConstraintViolation(
            ConstraintViolationException ex,
            HttpServletRequest request) {
        return buildErrorResponse(
                request,
                HttpStatus.BAD_REQUEST,
                "ERR_VALIDATION",
                ex.getMessage(),
                ex.getMessage(),
                ex);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuthentication(
            AuthenticationException ex,
            HttpServletRequest request) {
        return buildErrorResponse(
                request,
                HttpStatus.UNAUTHORIZED,
                "ERR_UNAUTHORIZED",
                ex.getMessage(),
                ex.getMessage(),
                ex);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(
            AccessDeniedException ex,
            HttpServletRequest request) {
        return buildErrorResponse(
                request,
                HttpStatus.FORBIDDEN,
                "ERR_FORBIDDEN",
                ex.getMessage(),
                ex.getMessage(),
                ex);
    }

    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
    public ResponseEntity<ApiResponse<Void>> handleNotFound(
            Exception ex,
            HttpServletRequest request) {
        String message = "Endpoint không tồn tại: " + request.getRequestURI();
        return buildErrorResponse(
                request,
                HttpStatus.NOT_FOUND,
                "ERR_NOT_FOUND",
                message,
                message,
                ex);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodNotSupported(
            HttpRequestMethodNotSupportedException ex,
            HttpServletRequest request) {
        return buildErrorResponse(
                request,
                HttpStatus.METHOD_NOT_ALLOWED,
                "ERR_METHOD_NOT_ALLOWED",
                ex.getMessage(),
                ex.getMessage(),
                ex);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnsupportedMediaType(
            HttpMediaTypeNotSupportedException ex,
            HttpServletRequest request) {
        String supported = ex.getSupportedMediaTypes().stream()
                .map(Object::toString)
                .collect(Collectors.joining(", "));
        String message = "Content-Type '" + ex.getContentType()
                + "' không được chấp nhận. Yêu cầu: " + supported;

        return buildErrorResponse(
                request,
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "ERR_UNSUPPORTED_MEDIA_TYPE",
                message,
                message,
                ex);
    }

    @ExceptionHandler(AppException.class)
    public ResponseEntity<ApiResponse<Void>> handleAppException(
            AppException ex,
            HttpServletRequest request) {
        return buildErrorResponse(
                request,
                ex.getErrorCode().getHttpStatus(),
                ex.getErrorCode().getCode(),
                ex.getMessage(),
                ex.getMessage(),
                ex);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneric(
            Exception ex,
            HttpServletRequest request) {
        return buildErrorResponse(
                request,
                HttpStatus.INTERNAL_SERVER_ERROR,
                "ERR_INTERNAL",
                "Đã xảy ra lỗi nội bộ.",
                buildDiagnosticMessage(ex),
                ex);
    }

    private ResponseEntity<ApiResponse<Void>> buildErrorResponse(
            HttpServletRequest request,
            HttpStatus status,
            String code,
            String clientMessage,
            String logMessage,
            Exception ex) {
        request.setAttribute("errorMessage", logMessage);
        request.setAttribute("clientErrorMessage", clientMessage);
        request.setAttribute("jakarta.servlet.error.exception", ex);
        request.setAttribute("javax.servlet.error.message", logMessage);

        return ResponseEntity.status(status)
                .body(ApiResponse.failure(code, clientMessage));
    }

    private String buildDiagnosticMessage(Throwable throwable) {
        Throwable root = throwable;
        while (root.getCause() != null) {
            root = root.getCause();
        }

        String message = root.getMessage();
        if (message == null || message.isBlank()) {
            return root.getClass().getSimpleName();
        }

        return root.getClass().getSimpleName() + ": " + message;
    }
}
