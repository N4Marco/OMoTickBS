package com.n4marco.omotickbsserver.cinema.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.Optional;

/**
 * Request dto cho update info của cinema
 */
@Data
@NoArgsConstructor
public class CinemaKybUpdateRequest {
        @Size(max = 100)
        private Optional<String> name = Optional.empty();

        private Optional<String> description = Optional.empty();

        @Size(max = 20)
        private Optional<String> hotline = Optional.empty();

        private Optional<String> address = Optional.empty();

        @Size(max = 100)
        private Optional<String> provinceName = Optional.empty();

        @DecimalMin(value = "-90.0")
        @DecimalMax(value = "90.0")
        private Optional<BigDecimal> lat = Optional.empty();

        @DecimalMin(value = "-180.0")
        @DecimalMax(value = "180.0")
        private Optional<BigDecimal> lng = Optional.empty();
}
