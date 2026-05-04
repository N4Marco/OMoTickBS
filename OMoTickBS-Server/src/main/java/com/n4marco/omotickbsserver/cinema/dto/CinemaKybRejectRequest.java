package com.n4marco.omotickbsserver.cinema.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request body cho PATCH /admin/kyb/{cinemaId}/reject.
 * Lý do từ chối bắt buộc để Brand Admin biết cần bổ sung/sửa đổi gì.
 */
public record CinemaKybRejectRequest(

        @NotBlank(message = "Lý do từ chối không được để trống.")
        @Size(max = 1000, message = "Lý do từ chối tối đa 1000 ký tự.")
        String reason

) {}
