package com.n4marco.omotickbsserver.cinema.dto;

import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocument;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocumentType;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;
import com.n4marco.omotickbsserver.shared.entity.MediaType;
import com.n4marco.omotickbsserver.shared.entity.VerificationMedia;
import com.n4marco.omotickbsserver.shared.util.NormalizeUtil;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Dto trả về khi brand admin cần xem lại thông tin rạp sau khi đã submit.
 */
public record CinemaKybOwnerDetailResponse(
        UUID id,
        String name,
        String logoUrl,
        String description,
        String hotline,
        String address,
        String provinceName,
        BigDecimal lat,
        BigDecimal lng,
        CinemaStatus status,
        String rejectionMessage,
        OffsetDateTime submittedAt,
        List<CKybODDocumentDto> documents
) {

    public static CinemaKybOwnerDetailResponse from(Cinema cinemaWithDocsWithMedias) {
        return new CinemaKybOwnerDetailResponse(
                cinemaWithDocsWithMedias.getId(),
                cinemaWithDocsWithMedias.getName(),
                cinemaWithDocsWithMedias.getLogoUrl(),
                cinemaWithDocsWithMedias.getDescription(),
                cinemaWithDocsWithMedias.getHotline(),
                cinemaWithDocsWithMedias.getAddress(),
                cinemaWithDocsWithMedias.getProvinceName(),
                cinemaWithDocsWithMedias.getLat(),
                cinemaWithDocsWithMedias.getLng(),
                cinemaWithDocsWithMedias.getStatus(),
                cinemaWithDocsWithMedias.getRejectionMessage(),
                cinemaWithDocsWithMedias.getSubmittedAt(),
                NormalizeUtil.mapList(cinemaWithDocsWithMedias.getDocuments(), CKybODDocumentDto::from)
        );
    }
}

record CKybODDocumentDto(
        UUID id,
        CinemaDocumentType documentType,
        String documentNumber,
        String legalRepresentativeName,
        LocalDate issueDate,
        LocalDate expiryDate,
        String documentNote,
        List<CKybODVerificationMediaDto> medias
) {
    public static CKybODDocumentDto from(CinemaDocument cinemaDocument) {
        return new CKybODDocumentDto(
                cinemaDocument.getId(),
                cinemaDocument.getDocumentType(),
                cinemaDocument.getDocumentNumber(),
                cinemaDocument.getLegalRepresentativeName(),
                cinemaDocument.getIssueDate(),
                cinemaDocument.getExpiryDate(),
                cinemaDocument.getDocumentNote(),
                NormalizeUtil.mapList(cinemaDocument.getMediaList(), CKybODVerificationMediaDto::from)
        );
    }
}

record CKybODVerificationMediaDto(
        UUID id,
        String fileUrl,
        MediaType fileType
) {
    public static CKybODVerificationMediaDto from(VerificationMedia media) {
        return new CKybODVerificationMediaDto(
                media.getId(),
                media.getFileUrl(),
                media.getFileType()
        );
    }
}

