package com.n4marco.omotickbsserver.brand.dto;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;

import java.util.UUID;

/**
 * Response trả về sau khi Super Admin duyệt brand.
 */
public record BrandKybApproveResponse(
        String name,
        BrandStatus status
) {
    public static BrandKybApproveResponse from(Brand brand) {
        return new BrandKybApproveResponse(
                brand.getName(),
                brand.getStatus()
        );
    }
}
