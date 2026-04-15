package com.n4marco.omotickbsserver.cinema.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/**
 * Payload JSON (RequestPart "cinema") khi tạo chi nhánh rạp mới (UC-023).
 */
public record CreateCinemaRequest(

        @NotBlank(message = "Tên rạp không được để trống.")
        @Size(max = 100, message = "Tên rạp tối đa 100 ký tự.")
        String name,

        @NotBlank(message = "Địa chỉ không được để trống.")
        String address,

        @NotBlank(message = "Tên tỉnh/thành không được để trống.")
        @Size(max = 100, message = "Tên tỉnh/thành tối đa 100 ký tự.")
        String provinceName,

        @NotNull(message = "Vĩ độ (lat) không được để trống.")
        @DecimalMin(value = "-90.0", message = "Vĩ độ phải từ -90 đến 90.")
        @DecimalMax(value = "90.0", message = "Vĩ độ phải từ -90 đến 90.")
        BigDecimal lat,

        @NotNull(message = "Kinh độ (longitude) không được để trống.")
        @DecimalMin(value = "-180.0", message = "Kinh độ phải từ -180 đến 180.")
        @DecimalMax(value = "180.0", message = "Kinh độ phải từ -180 đến 180.")
        BigDecimal longitude
) {}
