package com.n4marco.omotickbsserver.cinema.dto;

import com.n4marco.omotickbsserver.cinema.entity.Cinema;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Kết quả trả về khi khách cần thông tin tổng quan.
 */
public record CinemaPublicSummaryResponse(
        UUID cinemaId,
        String name,
        String address,
        String provinceName,
        BigDecimal lat,
        BigDecimal lng,
        String logoUrl,
        boolean isPrimary,
        Double distance
) {

    public static CinemaPublicSummaryResponse from(Cinema cinema, Double distance) {
        return new CinemaPublicSummaryResponse(
                cinema.getId(),
                cinema.getName(),
                cinema.getAddress(),
                cinema.getProvinceName(),
                cinema.getLat(),
                cinema.getLng(),
                cinema.getLogoUrl(),
                cinema.isPrimary(),
                distance
        );
    }

    public static CinemaPublicSummaryResponse from(CinemaCacheDto dto, Double distance) {
        return new CinemaPublicSummaryResponse(
                dto.id(),
                dto.name(),
                dto.address(),
                dto.provinceName(),
                dto.lat(),
                dto.lng(),
                dto.logoUrl(),
                dto.isPrimary(),
                distance
        );
    }
}
