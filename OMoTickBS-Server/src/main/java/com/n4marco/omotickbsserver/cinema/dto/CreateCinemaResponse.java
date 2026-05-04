package com.n4marco.omotickbsserver.cinema.dto;

import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;

import java.util.UUID;

/**
 * Kết quả trả về sau khi tạo chi nhánh rạp thành công (UC-023).
 */
public record CreateCinemaResponse(
        UUID cinemaId,
        String name,
        CinemaStatus status,
        boolean isPrimary
) {}
