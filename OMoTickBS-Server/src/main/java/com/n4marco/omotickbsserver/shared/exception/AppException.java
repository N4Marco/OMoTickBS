package com.n4marco.omotickbsserver.shared.exception;

import lombok.Getter;

import java.util.Map;

/**
 * Exception nghiệp vụ.
 * Trả về exception này trong services, {@link GlobalExceptionHandler} sẽ map nó vào ApiResponse.
 */
@Getter
public class AppException extends RuntimeException {

    private final ErrorCode errorCode;
    private final Map<String, Object> params;

    public AppException(ErrorCode errorCode) {
        this.errorCode = errorCode;
        this.params = null;
    }

    public AppException(ErrorCode errorCode, Map<String, Object> params) {
        this.errorCode = errorCode;
        this.params = params;
    }
}
