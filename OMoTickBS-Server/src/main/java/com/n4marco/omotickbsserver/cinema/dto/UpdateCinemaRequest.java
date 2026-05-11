package com.n4marco.omotickbsserver.cinema.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Request dto cho update info của cinema
 */
public record UpdateCinemaRequest(
        @Size(max = 100)
        String name,

        String address,

        @Size(max = 100)
        String provinceName,

        @DecimalMin(value = "-90.0")
        @DecimalMax(value = "90.0")
        BigDecimal lat,

        @DecimalMin(value = "-180.0")
        @DecimalMax(value = "180.0")
        BigDecimal longitude
) {}
