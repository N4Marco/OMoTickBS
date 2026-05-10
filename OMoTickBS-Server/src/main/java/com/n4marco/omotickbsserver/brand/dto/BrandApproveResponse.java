package com.n4marco.omotickbsserver.brand.dto;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;

import java.util.UUID;

/**
 * Response trả về sau khi Super Admin duyệt brand thành công.
 */
public record BrandApproveResponse(
        UUID brandId,
        String name,
        BrandStatus status
) {
    public static BrandApproveResponse from(Brand brand) {
        return new BrandApproveResponse(
                brand.getBrandId(),
                brand.getName(),
                brand.getStatus()
        );
    }
}
