package com.n4marco.omotickbsserver.shared.exception;

import lombok.Getter;

/**
 * Exception nghiệp vụ.
 * Trả về exception này trong services, {@link GlobalExceptionHandler} sẽ map nó vào ApiResponse.
 */
@Getter
public class AppException extends RuntimeException {

    private final ErrorCode errorCode;

    public AppException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    public AppException(ErrorCode errorCode, String customMessage) {
        super(customMessage);
        this.errorCode = errorCode;
    }
}
