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

    public AppException(ErrorCode errorCode) {
        this.errorCode = errorCode;
    }

    public AppException(ErrorCode errorCode, Map<String, Object> params) {
        this.errorCode = errorCode;
    }
}
