package com.n4marco.omotickbsserver.cinema.dto;

import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;

import java.time.OffsetDateTime;

/**
 * Dto trả về sau khi brand admin submit cinema
 */
public record CinemaKybSubmitResponse(
        CinemaStatus status,
        OffsetDateTime submittedAt
) {
    public static CinemaKybSubmitResponse from(Cinema cinema) {
        return new CinemaKybSubmitResponse(
                cinema.getStatus(),
                cinema.getSubmittedAt()
        );
    }
}
