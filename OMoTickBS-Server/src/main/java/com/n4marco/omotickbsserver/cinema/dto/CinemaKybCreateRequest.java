package com.n4marco.omotickbsserver.cinema.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;

/**
 * Payload trong request khi tạo chi nhánh rạp mới.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CinemaKybCreateRequest {
    
    @NotBlank
    @Size(max = 100)
    private String name;

    private Boolean sameAsBrand;

    private String description;

    @Size(max = 20)
    private String hotline;

    @NotBlank
    private String address;

    @NotBlank
    @Size(max = 100)
    private String provinceName;

    @NotNull
    @DecimalMin(value = "-90.0")
    @DecimalMax(value = "90.0")
    private BigDecimal lat;

    @NotNull
    @DecimalMin(value = "-180.0")
    @DecimalMax(value = "180.0")
    private BigDecimal lng;

    private MultipartFile logo;
}
