package com.n4marco.omotickbsserver.brand.dto;

import com.n4marco.omotickbsserver.brand.entity.BrandStatus;

import java.util.UUID;

/**
 * Response trả về sau khi Super Admin duyệt brand thành công.
 */
public record BrandApproveResponse(
        UUID brandId,
        String name,
        BrandStatus status,
        String message
) {}
