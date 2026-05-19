package com.n4marco.omotickbsserver.brand.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dto cho tạo draft brand của member.
 */
public record BrandKybCreateRequest(
        @NotBlank
        @Size(max = 100)
        String name,

        String description,

        @Size(max = 20)
        String hotline
) {}
