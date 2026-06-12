package com.n4marco.omotickbsserver.brand.dto;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.cinema.entity.Cinema;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Dto cho brand dạng tổng quát, hiện trên brands queue item list.
 */
public record BrandReviewSummaryResponse(
        UUID brandId,
        String name,
        String logoUrl,
        BRSOwnerDto ownerDto,
        String cinemaProvinceName,
        String cinemaAddress,
        OffsetDateTime submittedAt
) {
    public static BrandReviewSummaryResponse from(Brand brandWithOwner, Cinema cinema) {
        return new BrandReviewSummaryResponse(
                brandWithOwner.getId(),
                brandWithOwner.getName(),
                brandWithOwner.getLogoUrl(),
                BRSOwnerDto.from(brandWithOwner),
                cinema.getProvinceName(),
                cinema.getAddress(),
                brandWithOwner.getSubmittedAt()
        );
    }
}

record BRSOwnerDto(String ownerPhone, String ownerFullName) {
    public static BRSOwnerDto from(Brand brand) {
        return new BRSOwnerDto(
                brand.getOwner().getPhone(),
                brand.getOwner().getFullName()
        );
    }
}
