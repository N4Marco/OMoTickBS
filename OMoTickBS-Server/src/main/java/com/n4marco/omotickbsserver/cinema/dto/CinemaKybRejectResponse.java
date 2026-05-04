package com.n4marco.omotickbsserver.cinema.dto;

import java.util.UUID;

/**
 * Response trả về sau khi Super Admin từ chối hồ sơ KYB Cinema.
 * Trả về bởi PATCH /admin/kyb/{cinemaId}/reject (BE-029).
 */
public record CinemaKybRejectResponse(
        UUID cinemaId,
        String name,
        String message
) {}
