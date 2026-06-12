package com.n4marco.omotickbsserver.cinema.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

/**
 * Request dto cho update info của cinema
 */
@Data
@NoArgsConstructor
public class CinemaKybUpdateRequest {
        @Size(max = 100)
        private String name;

        private String description;

        @Size(max = 20)
        private String hotline;

        private String address;

        @Size(max = 100)
        private String provinceName;

        @DecimalMin(value = "-90.0")
        @DecimalMax(value = "90.0")
        private BigDecimal lat;

        @DecimalMin(value = "-180.0")
        @DecimalMax(value = "180.0")
        private BigDecimal lng;

        private Boolean sameAsBrand;
        private Boolean removeLogo;
        private MultipartFile logo;
}
