package com.n4marco.omotickbsserver.brand.dto;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;

import java.time.OffsetDateTime;

public record BrandKybSubmitResponse(
        BrandStatus status,
        OffsetDateTime submittedAt
) {
    public static BrandKybSubmitResponse from(Brand brand) {
        return new BrandKybSubmitResponse(
                brand.getStatus(),
                brand.getSubmittedAt()
        );
    }
}
