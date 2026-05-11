package com.n4marco.omotickbsserver.cinema.dto;

import com.n4marco.omotickbsserver.cinema.entity.Cinema;

import java.util.UUID;

/**
 * Response trả về sau khi Super Admin từ chối hồ sơ KYB Cinema.
 * Trả về bởi PATCH /admin/kyb/{cinemaId}/reject.
 */
public record CinemaKybRejectResponse(
        UUID cinemaId,
        String name,
        String message
) {
    public static CinemaKybRejectResponse from(Cinema cinema, String message) {
        return new CinemaKybRejectResponse(
                cinema.getCinemaId(),
                cinema.getName(),
                message
        );
    }
}
