package com.n4marco.omotickbsserver.brand.dto;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record BrandResponse(
        UUID brandId,
        String name,
        String logoUrl,
        String description,
        BrandStatus status,
        OffsetDateTime createdAt
) {
    public static BrandResponse from(Brand brand) {
        return new BrandResponse(
                brand.getBrandId(),
                brand.getName(),
                brand.getLogoUrl(),
                brand.getDescription(),
                brand.getStatus(),
                brand.getCreatedAt()
        );
    }
}
