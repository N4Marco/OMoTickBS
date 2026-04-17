package com.n4marco.omotickbsserver.cinema.dto;

import com.n4marco.omotickbsserver.brand.dto.CinemaDocumentDto;
import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Chi tiết hồ sơ KYB Cinema để Super Admin xem xét và duyệt.
 */
public record CinemaKybDetailResponse(
        UUID cinemaId,
        String name,
        String address,
        String provinceName,
        BigDecimal lat,
        BigDecimal longitude,
        CinemaStatus status,
        boolean isPrimary,
        UUID brandId,
        String brandName,
        String ownerEmail,
        String ownerFullName,
        OffsetDateTime submittedAt,
        OffsetDateTime createdAt,
        List<CinemaDocumentDto> documents
) {
    public static CinemaKybDetailResponse from(Cinema cinema, List<CinemaDocumentDto> documents) {
        String ownerEmail = cinema.getBrand() != null && cinema.getBrand().getOwner() != null
                ? cinema.getBrand().getOwner().getEmail()
                : null;
        String ownerFullName = cinema.getBrand() != null && cinema.getBrand().getOwner() != null
                ? cinema.getBrand().getOwner().getFullName()
                : null;
        return new CinemaKybDetailResponse(
                cinema.getCinemaId(),
                cinema.getName(),
                cinema.getAddress(),
                cinema.getProvinceName(),
                cinema.getLat(),
                cinema.getLongitude(),
                cinema.getStatus(),
                cinema.isPrimary(),
                cinema.getBrand() != null ? cinema.getBrand().getBrandId() : null,
                cinema.getBrand() != null ? cinema.getBrand().getName() : null,
                ownerEmail,
                ownerFullName,
                cinema.getSubmittedAt(),
                cinema.getCreatedAt(),
                documents
        );
    }
}
