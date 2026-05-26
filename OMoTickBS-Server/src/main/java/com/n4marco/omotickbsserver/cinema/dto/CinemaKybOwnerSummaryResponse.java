package com.n4marco.omotickbsserver.cinema.dto;

import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record CinemaKybOwnerSummaryResponse(
        UUID id,
        String name,
        String address,
        CinemaStatus status,
        OffsetDateTime verifyAt,
        String verifyBy,
        String rejectionMessage,
        OffsetDateTime submittedAt,
        OffsetDateTime updatedAt
) {

    public static CinemaKybOwnerSummaryResponse from(Cinema cinema) {
        return new CinemaKybOwnerSummaryResponse(
                cinema.getId(),
                cinema.getName(),
                cinema.getAddress(),
                cinema.getStatus(),
                cinema.getVerifyAt(),
                cinema.getVerifyBy(),
                cinema.getRejectionMessage(),
                cinema.getSubmittedAt(),
                cinema.getUpdatedAt()
        );
    }
}
