package com.n4marco.omotickbsserver.cinema.dto;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Dto trả về khi super admin xem list cinema đăng ký kyb tổng quan.
 */
public record CinemaReviewSummaryResponse(
        UUID id,
        String name,
        String address,
        String provinceName,
        CinemaStatus status,
        CRSBrandDto brand,
        OffsetDateTime submittedAt
) {
    public static CinemaReviewSummaryResponse from(Cinema cinemaWithBrand) {
        return new CinemaReviewSummaryResponse(
                cinemaWithBrand.getId(),
                cinemaWithBrand.getName(),
                cinemaWithBrand.getAddress(),
                cinemaWithBrand.getProvinceName(),
                cinemaWithBrand.getStatus(),
                CRSBrandDto.from(cinemaWithBrand.getBrand()),
                cinemaWithBrand.getSubmittedAt()
        );
    }
}

record CRSBrandDto(
        UUID id,
        String name,
        String logoUrl,
        OffsetDateTime activatedAt
) {
    public static CRSBrandDto from(Brand brand) {
        return new CRSBrandDto(
                brand.getId(),
                brand.getName(),
                brand.getLogoUrl(),
                brand.getActivatedAt()
        );
    }
}
