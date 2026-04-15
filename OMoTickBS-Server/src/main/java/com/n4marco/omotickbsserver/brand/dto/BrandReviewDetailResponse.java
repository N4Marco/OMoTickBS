package com.n4marco.omotickbsserver.brand.dto;

import com.n4marco.omotickbsserver.brand.entity.BrandStatus;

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
) {}
