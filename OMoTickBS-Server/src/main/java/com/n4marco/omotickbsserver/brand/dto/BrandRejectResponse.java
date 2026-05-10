package com.n4marco.omotickbsserver.brand.dto;

import com.n4marco.omotickbsserver.brand.entity.Brand;

import java.util.UUID;

/**
 * Response trả về sau khi Super Admin từ chối brand thành công.
 * Brand status vẫn giữ PENDING để đối tác có thể bổ sung và nộp lại.
 */
public record BrandRejectResponse(
        UUID brandId,
        String name,
        String message
) {
    public static BrandRejectResponse from(Brand brand, String message) {
        return new BrandRejectResponse(
                brand.getBrandId(),
                brand.getName(),
                message
        );
    }
}
