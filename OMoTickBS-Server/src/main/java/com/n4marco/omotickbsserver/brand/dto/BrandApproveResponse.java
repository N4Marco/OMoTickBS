package com.n4marco.omotickbsserver.brand.dto;

import com.n4marco.omotickbsserver.brand.entity.BrandStatus;

import java.util.UUID;

/**
 * Response trả về sau khi Super Admin duyệt brand thành công.
 * Theo spec: {@code {brand, message}} — trả về thông tin tóm tắt brand + thông báo.
 */
public record BrandApproveResponse(
        UUID brandId,
        String name,
        BrandStatus status,
        String message
) {}
