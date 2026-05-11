package com.n4marco.omotickbsserver.cinema.dto;

import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Kết quả trả về sau khi tạo draft, submit
 */
public record CinemaResponse(
        UUID cinemaId,
        String name,
        String address,
        String provinceName,
        BigDecimal lat,
        BigDecimal longitude,
        String logo,
        CinemaStatus status,
        boolean isPrimary,
        OffsetDateTime submittedAt,
        OffsetDateTime createdAt
) {
    public static CinemaResponse from(Cinema cinema) {
        return new CinemaResponse(
                cinema.getCinemaId(),
                cinema.getName(),
                cinema.getAddress(),
                cinema.getProvinceName(),
                cinema.getLat(),
                cinema.getLongitude(),
                cinema.getBrand() != null ? cinema.getBrand().getLogoUrl() : null,
                cinema.getStatus(),
                cinema.isPrimary(),
                cinema.getSubmittedAt(),
                cinema.getCreatedAt()
        );
    }
}
