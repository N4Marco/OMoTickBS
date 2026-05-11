package com.n4marco.omotickbsserver.cinema.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/**
 * Payload JSON trong request body khi tạo chi nhánh rạp mới.
 */
public record CreateCinemaRequest(
        @NotBlank
        @Size(max = 100)
        String name,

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
        BigDecimal longitude
) {}
