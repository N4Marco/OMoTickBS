package com.n4marco.omotickbsserver.brand.dto;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Dto trả về sau khi update info draft.
 */
public record BrandKybUpdateResponse(
        String name,
        String logoUrl,
        String description,
        OffsetDateTime updatedAt
) {
    public static BrandKybUpdateResponse from(Brand brand) {
        return new BrandKybUpdateResponse(
                brand.getName(),
                brand.getLogoUrl(),
                brand.getDescription(),
                brand.getUpdatedAt()
        );
    }
}
