package com.n4marco.omotickbsserver.cinema.dto;

import com.n4marco.omotickbsserver.cinema.entity.CinemaDocument;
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
) {
    public static CinemaDocumentDto from(CinemaDocument doc, List<String> fileUrls) {
        return new CinemaDocumentDto(
                doc.getId(),
                doc.getDocumentType(),
                doc.getDocumentNote(),
                doc.getVerificationStatus(),
                fileUrls
        );
    }
}
