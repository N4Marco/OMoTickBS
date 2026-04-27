package com.n4marco.omotickbsserver.brand.dto;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * DTO phản hồi chứa thông tin tổng quan hoặc chi tiết của một Brand.
 */
public record BrandResponse(
        UUID brandId,
        String name,
        String logoUrl,
        String description,
        BrandStatus status,
        OffsetDateTime createdAt,
        List<BrandDocumentDto> documents
) {
    public static BrandResponse from(Brand brand) {
        List<BrandDocumentDto> docs = brand.getDocuments() == null ? List.of() :
                brand.getDocuments().stream().map(BrandDocumentDto::from).toList();
        return from(brand, docs);
    }

    public static BrandResponse from(Brand brand, List<BrandDocumentDto> documents) {
        return new BrandResponse(
                brand.getBrandId(),
                brand.getName(),
                brand.getLogoUrl(),
                brand.getDescription(),
                brand.getStatus(),
                brand.getCreatedAt(),
                documents
        );
    }
}
