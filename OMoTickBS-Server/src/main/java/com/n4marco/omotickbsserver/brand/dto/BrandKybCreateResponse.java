package com.n4marco.omotickbsserver.brand.dto;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Dto trả về sau khi create info draft.
 */
public record BrandKybCreateResponse(
        UUID brandId,
        String name,
        String logoUrl,
        String description,
        BrandStatus status,
        OffsetDateTime createdAt
) {
    public static BrandKybCreateResponse from(Brand brand) {
        return new BrandKybCreateResponse(
                brand.getId(),
                brand.getName(),
                brand.getLogoUrl(),
                brand.getDescription(),
                brand.getStatus(),
                brand.getCreatedAt()
        );
    }
}
