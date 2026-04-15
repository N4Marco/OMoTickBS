package com.n4marco.omotickbsserver.brand.dto;

import jakarta.validation.constraints.Size;

public record UpdateBrandRequest(

        @Size(min = 1, max = 100, message = "Tên thương hiệu tối đa 100 ký tự.")
        String name,

        String description
) {}
