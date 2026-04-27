package com.n4marco.omotickbsserver.brand.dto;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;
import com.n4marco.omotickbsserver.cinema.dto.CinemaDocumentDto;
import com.n4marco.omotickbsserver.cinema.dto.CinemaDto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record BrandReviewDetailResponse(
        UUID brandId,
        String name,
        String logoUrl,
        String description,
        BrandStatus status,
        String ownerEmail,
        String ownerFullName,
        OffsetDateTime createdAt,
        OffsetDateTime submittedAt,
        List<BrandDocumentDto> brandDocuments,
        CinemaDto primaryCinema,
        List<CinemaDocumentDto> cinemaDocuments
) {
    public static BrandReviewDetailResponse from(
            Brand brand,
            List<BrandDocumentDto> brandDocuments,
            CinemaDto primaryCinema,
            List<CinemaDocumentDto> cinemaDocuments
    ) {
        return new BrandReviewDetailResponse(
                brand.getBrandId(),
                brand.getName(),
                brand.getLogoUrl(),
                brand.getDescription(),
                brand.getStatus(),
                brand.getOwner() != null ? brand.getOwner().getEmail() : null,
                brand.getOwner() != null ? brand.getOwner().getFullName() : null,
                brand.getCreatedAt(),
                brand.getSubmittedAt(),
                brandDocuments,
                primaryCinema,
                cinemaDocuments
        );
    }
}
