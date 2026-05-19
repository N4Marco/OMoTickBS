package com.n4marco.omotickbsserver.cinema.dto;

import com.n4marco.omotickbsserver.cinema.entity.Cinema;

import java.util.UUID;

/**
 * Response trả về sau khi Super Admin từ chối hồ sơ KYB Cinema.
 */
public record CinemaKybRejectResponse(
        String name,
        String message
) {
    public static CinemaKybRejectResponse from(Cinema cinema) {
        return new CinemaKybRejectResponse(
                cinema.getName(),
                cinema.getRejectionMessage()
        );
    }
}
