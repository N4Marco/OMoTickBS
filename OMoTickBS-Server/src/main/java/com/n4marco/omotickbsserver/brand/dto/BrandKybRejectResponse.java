package com.n4marco.omotickbsserver.brand.dto;

import com.n4marco.omotickbsserver.brand.entity.Brand;

import java.util.UUID;

/**
 * Response trả về sau khi Super Admin từ chối brand.
 */
public record BrandKybRejectResponse(
        String name,
        String message
) {
    public static BrandKybRejectResponse from(Brand brand, String message) {
        return new BrandKybRejectResponse(
                brand.getName(),
                message
        );
    }
}
