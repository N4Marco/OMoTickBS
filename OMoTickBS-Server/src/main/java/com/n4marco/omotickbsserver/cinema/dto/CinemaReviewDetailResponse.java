package com.n4marco.omotickbsserver.cinema.dto;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocument;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocumentType;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;
import com.n4marco.omotickbsserver.shared.entity.MediaType;
import com.n4marco.omotickbsserver.shared.entity.VerificationMedia;
import com.n4marco.omotickbsserver.shared.entity.VerificationStatus;
import com.n4marco.omotickbsserver.shared.util.NormalizeUtil;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Chi tiết hồ sơ KYB Cinema để Super Admin xem xét và duyệt.
 */
public record CinemaReviewDetailResponse(
        UUID cinemaId,
        String name,
        String logoUrl,
        String description,
        String hotline,
        String address,
        String provinceName,
        BigDecimal lat,
        BigDecimal longitude,
        CinemaStatus status,
        OffsetDateTime submittedAt,
        List<CKybDDocumentDto> documents,
        CKybDBrandDto brand
) {
    public static CinemaReviewDetailResponse from(Cinema cinemaWithDocsWithMedias) {
        return new CinemaReviewDetailResponse(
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
                cinemaWithDocsWithMedias.getSubmittedAt(),
                NormalizeUtil.mapList(cinemaWithDocsWithMedias.getDocuments(), CKybDDocumentDto::from),
                CKybDBrandDto.from(cinemaWithDocsWithMedias.getBrand())
        );
    }
}

record CKybDBrandDto(
        UUID id,
        String logoUrl,
        String name
) {
    public static CKybDBrandDto from(Brand brand) {
        return new CKybDBrandDto(
                brand.getId(),
                brand.getLogoUrl(),
                brand.getName()
        );
    }
}

record CKybDDocumentDto(
        UUID id,
        CinemaDocumentType documentType,
        String documentNumber,
        String legalRepresentative,
        LocalDate issueDate,
        LocalDate expiryDate,
        VerificationStatus verificationStatus,
        String note,
        List<CKybVerificationMediaDto> medias
) {
    public static CKybDDocumentDto from(CinemaDocument cinemaDocument) {
        return new CKybDDocumentDto(
                cinemaDocument.getId(),
                cinemaDocument.getDocumentType(),
                cinemaDocument.getDocumentNumber(),
                cinemaDocument.getLegalRepresentativeName(),
                cinemaDocument.getIssueDate(),
                cinemaDocument.getExpiryDate(),
                cinemaDocument.getVerificationStatus(),
                cinemaDocument.getDocumentNote(),
                NormalizeUtil.mapList(cinemaDocument.getMediaList(), CKybVerificationMediaDto::from)
        );
    }
}

record CKybVerificationMediaDto(
        UUID id,
        String fileUrl,
        MediaType fileType
) {
    public static CKybVerificationMediaDto from(VerificationMedia verificationMedia) {
        return new  CKybVerificationMediaDto(
                verificationMedia.getId(),
                verificationMedia.getFileUrl(),
                verificationMedia.getFileType()
        );
    }
}
