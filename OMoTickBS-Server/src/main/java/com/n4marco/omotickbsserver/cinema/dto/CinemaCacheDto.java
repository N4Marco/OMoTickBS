package com.n4marco.omotickbsserver.cinema.dto;

import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import java.math.BigDecimal;
import java.util.UUID;

public record CinemaCacheDto(
        UUID id,
        String name,
        String description,
        String hotline,
        String address,
        String provinceName,
        BigDecimal lat,
        BigDecimal lng,
        String logoUrl,
        boolean isPrimary
) {
    public static CinemaCacheDto from(Cinema cinema) {
        String resolvedLogoUrl = cinema.getLogoUrl() != null 
                ? cinema.getLogoUrl() 
                : (cinema.getBrand() != null ? cinema.getBrand().getLogoUrl() : null);
        return new CinemaCacheDto(
                cinema.getId(),
                cinema.getName(),
                cinema.getDescription(),
                cinema.getHotline(),
                cinema.getAddress(),
                cinema.getProvinceName(),
                cinema.getLat(),
                cinema.getLng(),
                resolvedLogoUrl,
                cinema.isPrimary()
        );
    }
}
