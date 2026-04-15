package com.n4marco.omotickbsserver.brand.dto;

import com.n4marco.omotickbsserver.brand.entity.BrandDocumentType;
import com.n4marco.omotickbsserver.shared.entity.VerificationStatus;

import java.util.List;
import java.util.UUID;

public record BrandDocumentDto(
        UUID id,
        BrandDocumentType documentType,
        String documentNote,
        VerificationStatus verificationStatus,
        List<String> fileUrls
) {}
