package com.n4marco.omotickbsserver.shared.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Domain exception with a machine-readable error code and HTTP status.
 * Throw this from services; {@link GlobalExceptionHandler} will map it to ApiResponse.
 */
@Getter
public class AppException extends RuntimeException {

    private final String code;
    private final HttpStatus status;

    public AppException(String code, String message, HttpStatus status) {
        super(message);
        this.code = code;
        this.status = status;
    }

    // ─── Convenience factories ────────────────────────────────────────────

    public static AppException badRequest(String code, String message) {
        return new AppException(code, message, HttpStatus.BAD_REQUEST);
    }

    public static AppException notFound(String code, String message) {
        return new AppException(code, message, HttpStatus.NOT_FOUND);
    }

    public static AppException conflict(String code, String message) {
        return new AppException(code, message, HttpStatus.CONFLICT);
    }

    public static AppException unauthorized(String code, String message) {
        return new AppException(code, message, HttpStatus.UNAUTHORIZED);
    }

    public static AppException forbidden(String code, String message) {
        return new AppException(code, message, HttpStatus.FORBIDDEN);
    }
}
