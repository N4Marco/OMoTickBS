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
                cinema.getLogoUrl(),
                cinema.isPrimary(),
                distance
        );
    }

    public static CinemaPublicDetailResponse from(CinemaCacheDto dto, Double distance) {
        return new CinemaPublicDetailResponse(
                dto.id(),
                dto.name(),
                dto.description(),
                dto.hotline(),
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
