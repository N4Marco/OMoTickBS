package com.n4marco.omotickbsserver.brand.dto;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record BrandReviewSummaryResponse(
        UUID brandId,
        String name,
        String logoUrl,
        BrandStatus status,
        String ownerEmail,
        String ownerFullName,
        OffsetDateTime createdAt,
        OffsetDateTime submittedAt
) {
    public static BrandReviewSummaryResponse from(Brand brand) {
        return new BrandReviewSummaryResponse(
                brand.getBrandId(),
                brand.getName(),
                brand.getLogoUrl(),
                brand.getStatus(),
                brand.getOwner() != null ? brand.getOwner().getEmail() : null,
                brand.getOwner() != null ? brand.getOwner().getFullName() : null,
                brand.getCreatedAt(),
                brand.getSubmittedAt()
        );
    }
}
