package com.n4marco.omotickbsserver.shared.response;

import java.util.Map;

/**
 * Error block bọc trong api response khi success=false.
 */
public record ApiError(String code, Map<String, Object> params) {
    public ApiError(String code) {
        this(code, null);
    }
}
