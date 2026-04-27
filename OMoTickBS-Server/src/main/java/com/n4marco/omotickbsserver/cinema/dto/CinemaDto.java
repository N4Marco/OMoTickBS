package com.n4marco.omotickbsserver.cinema.dto;

import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;

import java.math.BigDecimal;
import java.util.UUID;

public record CinemaDto(
        UUID cinemaId,
        String name,
        String address,
        String provinceName,
        BigDecimal lat,
        BigDecimal longitude,
        CinemaStatus status
) {
    public static CinemaDto from(Cinema cinema) {
        return new CinemaDto(
                cinema.getCinemaId(),
                cinema.getName(),
                cinema.getAddress(),
                cinema.getProvinceName(),
                cinema.getLat(),
                cinema.getLongitude(),
                cinema.getStatus()
        );
    }
}
