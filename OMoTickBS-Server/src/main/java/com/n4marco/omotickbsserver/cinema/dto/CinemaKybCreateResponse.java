package com.n4marco.omotickbsserver.cinema.dto;

import com.n4marco.omotickbsserver.cinema.entity.Cinema;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Kết quả trả về sau khi tạo chi nhánh rạp thành công.
 */
public record CinemaKybCreateResponse(
        UUID cinemaId,
        String name,
        String hotline,
        String address,
        String provinceName,
        String description,
        Number lat,
        Number lng,
        boolean isPrimary,
        String logoUrl,
        OffsetDateTime createdAt
) {
    public static CinemaKybCreateResponse from(Cinema cinema) {
        return new CinemaKybCreateResponse(
                cinema.getId(),
                cinema.getName(),
                cinema.getHotline(),
                cinema.getAddress(),
                cinema.getProvinceName(),
                cinema.getDescription(),
                cinema.getLat(),
                cinema.getLng(),
                cinema.isPrimary(),
                cinema.getLogoUrl(),
                cinema.getCreatedAt()
        );
    }
}
