package com.n4marco.omotickbsserver.cinema.dto;

import com.n4marco.omotickbsserver.cinema.entity.Cinema;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Kết quả trả về khi khách cần thông tin chi tiết.
 */
public record CinemaPublicDetailResponse(
        UUID cinemaId,
        String name,
        String description,
        String hotline,
        String address,
        String provinceName,
        BigDecimal lat,
        BigDecimal lng,
        String logoUrl,
        boolean isPrimary,
        Double distance
) {
    public static CinemaPublicDetailResponse from(Cinema cinema, Double distance) {
        return new CinemaPublicDetailResponse(
                cinema.getId(),
                cinema.getName(),
                cinema.getDescription(),
                cinema.getHotline(),
                cinema.getAddress(),
                cinema.getProvinceName(),
                cinema.getLat(),
                cinema.getLng(),
                cinema.getLogoUrl() != null ? cinema.getLogoUrl() : (cinema.getBrand() != null ? cinema.getBrand().getLogoUrl() : null),
                cinema.isPrimary(),
                distance
        );
    }
}
