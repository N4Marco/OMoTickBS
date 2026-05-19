package com.n4marco.omotickbsserver.brand.dto;

import jakarta.validation.constraints.*;

/**
 * Dto khi member muốn update thông tin brand cơ bản của họ.
 */
public record BrandKybUpdateRequest(
        @Size(max = 100)
        String name,

        String description,

        @Size(max = 20)
        String hotline,

        Boolean removeLogo
) {}
