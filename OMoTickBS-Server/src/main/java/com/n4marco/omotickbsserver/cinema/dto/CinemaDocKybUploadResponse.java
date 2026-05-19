package com.n4marco.omotickbsserver.cinema.dto;

import com.n4marco.omotickbsserver.cinema.entity.CinemaDocument;
import com.n4marco.omotickbsserver.shared.entity.MediaType;
import com.n4marco.omotickbsserver.shared.entity.VerificationMedia;
import com.n4marco.omotickbsserver.shared.util.NormalizeUtil;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record CinemaDocKybUploadResponse(
        UUID id,
        String documentNumber,
        String legalRepresentativeName,
        LocalDate issueDate,
        LocalDate expiryDate,
        OffsetDateTime createdAt,
        String documentNote,
        String note,
        List<CDKybUlVerificationMediaDto> medias
) {
    public static CinemaDocKybUploadResponse from(CinemaDocument cinemaDoc) {
        return new CinemaDocKybUploadResponse(
                cinemaDoc.getId(),
                cinemaDoc.getDocumentNumber(),
                cinemaDoc.getLegalRepresentativeName(),
                cinemaDoc.getIssueDate(),
                cinemaDoc.getExpiryDate(),
                cinemaDoc.getCreatedAt(),
                cinemaDoc.getDocumentNote(),
                cinemaDoc.getDocumentNote(),
                NormalizeUtil.mapList(cinemaDoc.getMediaList(), CDKybUlVerificationMediaDto::from)
        );
    }
}

record CDKybUlVerificationMediaDto(
        UUID id,
        String fileUrl,
        MediaType fileType
) {
    public static CDKybUlVerificationMediaDto from(VerificationMedia verificationMedia) {
        return new CDKybUlVerificationMediaDto(
                verificationMedia.getId(),
                verificationMedia.getFileUrl(),
                verificationMedia.getFileType()
        );
    }
}
