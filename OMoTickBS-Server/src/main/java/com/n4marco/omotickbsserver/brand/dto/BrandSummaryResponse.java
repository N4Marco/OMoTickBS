package com.n4marco.omotickbsserver.brand.dto;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * DTO rút gọn dùng cho danh sách hồ sơ Brand của tôi.
 */
public record BrandSummaryResponse(
        UUID brandId,
        String name,
        BrandStatus status,
        OffsetDateTime createdAt,
        OffsetDateTime submittedAt,
        int documentCount
) {
    public static BrandSummaryResponse from(Brand brand) {
        return new BrandSummaryResponse(
                brand.getBrandId(),
                brand.getName(),
                brand.getStatus(),
                brand.getCreatedAt(),
                brand.getSubmittedAt(),
                brand.getDocuments() != null ? brand.getDocuments().size() : 0
        );
    }
}
