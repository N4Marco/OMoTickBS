package com.n4marco.omotickbsserver.cinema.dto;

import com.n4marco.omotickbsserver.cinema.entity.Cinema;

import java.math.BigDecimal;

/**
 * Response dto cho update info của cinema trong kyb
 */
public record CinemaKybUpdateResponse(
        String name,
        String address,
        String provinceName,
        BigDecimal lat,
        BigDecimal lng,
        String logoUrl,
        String description,
        String hotline
) {
    public static CinemaKybUpdateResponse from(Cinema cinema) {
        return new CinemaKybUpdateResponse(
                cinema.getName(),
                cinema.getAddress(),
                cinema.getProvinceName(),
                cinema.getLat(),
                cinema.getLng(),
                cinema.getLogoUrl(),
                cinema.getDescription(),
                cinema.getHotline()
        );
    }
}
