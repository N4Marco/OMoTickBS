package com.n4marco.omotickbsserver.shared.response;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Record tiêu chuẩn, bọc trong mọi api response.
 * <ul>
 *   <li>Success: {@code {success:true, data:{...}}}</li>
 *   <li>Failure: {@code {success:false, error:{code:"ERR_X"}}}</li>
 * </ul>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(boolean success, T data, ApiError error) {

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, data, null);
    }

    public static <T> ApiResponse<T> failure(String code) {
        return new ApiResponse<>(false, null, new ApiError(code));
    }
}
