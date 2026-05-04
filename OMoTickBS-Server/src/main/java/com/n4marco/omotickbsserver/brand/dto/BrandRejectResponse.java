package com.n4marco.omotickbsserver.brand.dto;

import java.util.UUID;

/**
 * Response trả về sau khi Super Admin từ chối brand thành công.
 * Brand status vẫn giữ PENDING để đối tác có thể bổ sung và nộp lại.
 * Theo spec: {@code {brand, message}} — trả về thông tin tóm tắt brand + thông báo.
 */
public record BrandRejectResponse(
        UUID brandId,
        String name,
        String message
) {}
