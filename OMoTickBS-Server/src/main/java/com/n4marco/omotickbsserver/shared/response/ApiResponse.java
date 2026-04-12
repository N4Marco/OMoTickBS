package com.n4marco.omotickbsserver.shared.response;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Standard envelope for all API responses.
 * <ul>
 *   <li>Success: {@code {success:true, data:{...}}}</li>
 *   <li>Failure: {@code {success:false, error:{code:"ERR_X", message:"..."}}}</li>
 * </ul>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(boolean success, T data, ApiError error) {

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, data, null);
    }

    public static <T> ApiResponse<T> failure(String code, String message) {
        return new ApiResponse<>(false, null, new ApiError(code, message));
    }
}
