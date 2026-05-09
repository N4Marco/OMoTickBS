package com.n4marco.omotickbsserver.brand.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateBrandRequest(
        @NotBlank
        @Size(max = 100)
        String name,

        String description
) {}
