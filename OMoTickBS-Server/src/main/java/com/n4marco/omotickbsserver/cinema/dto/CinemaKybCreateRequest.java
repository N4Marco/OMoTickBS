package com.n4marco.omotickbsserver.cinema.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/**
 * Payload JSON trong request body khi tạo chi nhánh rạp mới.
 */
public record CinemaKybCreateRequest(
        @NotBlank
        @Size(max = 100)
        String name,

        Boolean sameAsBrand,

        String description,

        @Size(max = 20)
        String hotline,

        @NotBlank
        String address,

        @NotBlank
        @Size(max = 100)
        String provinceName,

        @NotNull
        @DecimalMin(value = "-90.0")
        @DecimalMax(value = "90.0")
        BigDecimal lat,

        @NotNull
        @DecimalMin(value = "-180.0")
        @DecimalMax(value = "180.0")
        BigDecimal lng
) {}
