package com.n4marco.omotickbsserver.cinema.dto;

import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;

import java.util.UUID;

/**
 * Response trả về sau khi Super Admin duyệt KYB Cinema thành công.
 */
public record CinemaKybApproveResponse(
        UUID cinemaId,
        String name,
        CinemaStatus status
) {
    public static CinemaKybApproveResponse from(Cinema cinema) {
        return new CinemaKybApproveResponse(
                cinema.getCinemaId(),
                cinema.getName(),
                cinema.getStatus()
        );
    }
}
