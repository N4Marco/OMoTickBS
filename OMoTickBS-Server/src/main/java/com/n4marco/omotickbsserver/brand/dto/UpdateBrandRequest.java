package com.n4marco.omotickbsserver.brand.dto;

import jakarta.validation.constraints.Size;

/**
 * DTO yêu cầu cập nhật thông tin Brand.
 */
public record UpdateBrandRequest(
        @Size(max = 100)
        String name,
        String description,
        Boolean removeLogo
) {}
