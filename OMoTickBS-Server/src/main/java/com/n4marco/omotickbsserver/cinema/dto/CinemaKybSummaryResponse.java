package com.n4marco.omotickbsserver.cinema.dto;

import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Tóm tắt hồ sơ KYB Cinema trong review queue của Super Admin.
 * Trả về bởi GET /admin/kyb (BE-029).
 */
public record CinemaKybSummaryResponse(
        UUID cinemaId,
        String name,
        String address,
        String provinceName,
        CinemaStatus status,
        boolean isPrimary,
        UUID brandId,
        String brandName,
        String ownerEmail,
        OffsetDateTime submittedAt,
        OffsetDateTime createdAt
) {
    public static CinemaKybSummaryResponse from(Cinema cinema) {
        String ownerEmail = cinema.getBrand() != null && cinema.getBrand().getOwner() != null
                ? cinema.getBrand().getOwner().getEmail()
                : null;
        return new CinemaKybSummaryResponse(
                cinema.getCinemaId(),
                cinema.getName(),
                cinema.getAddress(),
                cinema.getProvinceName(),
                cinema.getStatus(),
                cinema.isPrimary(),
                cinema.getBrand() != null ? cinema.getBrand().getBrandId() : null,
                cinema.getBrand() != null ? cinema.getBrand().getName() : null,
                ownerEmail,
                cinema.getSubmittedAt(),
                cinema.getCreatedAt()
        );
    }
}
