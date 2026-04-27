package com.n4marco.omotickbsserver.brand.dto;

import jakarta.validation.constraints.Size;

/**
 * DTO yêu cầu cập nhật thông tin Brand.
 */
public record UpdateBrandRequest(
        @Size(max = 100, message = "Tên thương hiệu tối đa 100 ký tự.")
        String name,
        String description,
        Boolean removeLogo
) {}
