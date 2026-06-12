package com.n4marco.omotickbsserver.cinema.dto;

import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record CinemaKybOwnerSummaryResponse(
        UUID id,
        String name,
        String logoUrl,
        boolean isPrimary,
        CinemaStatus status,
        OffsetDateTime verifyAt,
        String verifyBy,
        OffsetDateTime submittedAt,
        OffsetDateTime createdAt,
        String rejectionMessage
) {

    public static CinemaKybOwnerSummaryResponse from(Cinema cinema) {
        return new CinemaKybOwnerSummaryResponse(
                cinema.getId(),
                cinema.getName(),
                cinema.getLogoUrl(),
                cinema.isPrimary(),
                cinema.getStatus(),
                cinema.getVerifyAt(),
                cinema.getVerifyBy(),
                cinema.getSubmittedAt(),
                cinema.getCreatedAt(),
                cinema.getRejectionMessage()
        );
    }
}
