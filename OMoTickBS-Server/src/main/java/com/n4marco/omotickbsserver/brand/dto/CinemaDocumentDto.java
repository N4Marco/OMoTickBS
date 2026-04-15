package com.n4marco.omotickbsserver.brand.dto;

import com.n4marco.omotickbsserver.cinema.entity.CinemaDocumentType;
import com.n4marco.omotickbsserver.shared.entity.VerificationStatus;

import java.util.List;
import java.util.UUID;

public record CinemaDocumentDto(
        UUID id,
        CinemaDocumentType documentType,
        String documentNote,
        VerificationStatus verificationStatus,
        List<String> fileUrls
) {}
