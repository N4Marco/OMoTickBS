package com.n4marco.omotickbsserver.cinema.dto;

import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;

import java.util.UUID;

/**
 * Kết quả trả về sau khi tạo chi nhánh rạp thành công.
 */
public record CreateCinemaResponse(
        UUID cinemaId,
        String name,
        CinemaStatus status,
        boolean isPrimary
) {
    public static CreateCinemaResponse from(Cinema cinema) {
        return new CreateCinemaResponse(
                cinema.getCinemaId(),
                cinema.getName(),
                cinema.getStatus(),
                cinema.isPrimary()
        );
    }
}
