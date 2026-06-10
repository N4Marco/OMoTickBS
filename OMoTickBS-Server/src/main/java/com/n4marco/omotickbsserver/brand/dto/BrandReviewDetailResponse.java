package com.n4marco.omotickbsserver.brand.dto;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandDocument;
import com.n4marco.omotickbsserver.brand.entity.BrandDocumentType;
import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocument;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocumentType;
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
 * Dto cho super admin review chi tiết brand mới.
 */
public record BrandReviewDetailResponse(
        UUID id,
        String name,
        String logoUrl,
        String description,
        String hotline,
        OffsetDateTime submittedAt,
        BRDOwnerDto owner,
        List<BRDDocumentDto> documents,
        BRDPrimaryCinemaDto primaryCinema
) {

    public static BrandReviewDetailResponse from(Brand brandWithOwnerAndDocsWithMedias, Cinema primaryCinemaWithDocsWithMedias) {
        return new BrandReviewDetailResponse(
                brandWithOwnerAndDocsWithMedias.getId(),
                brandWithOwnerAndDocsWithMedias.getName(),
                brandWithOwnerAndDocsWithMedias.getLogoUrl(),
                brandWithOwnerAndDocsWithMedias.getDescription(),
                brandWithOwnerAndDocsWithMedias.getHotline(),
                brandWithOwnerAndDocsWithMedias.getSubmittedAt(),
                BRDOwnerDto.from(brandWithOwnerAndDocsWithMedias),
                NormalizeUtil.mapList(brandWithOwnerAndDocsWithMedias.getDocuments(), BRDDocumentDto::from),
                primaryCinemaWithDocsWithMedias == null ? null : BRDPrimaryCinemaDto.from(primaryCinemaWithDocsWithMedias)
        );
    }
}

record BRDOwnerDto(
        UUID id,
        String avatarUrl,
        String email,
        String fullName
) {
    public static BRDOwnerDto from(Brand brand) {
        return new BRDOwnerDto(
                brand.getOwner().getId(),
                brand.getOwner().getAvatarUrl(),
                brand.getOwner().getEmail(),
                brand.getOwner().getFullName()
        );
    }
}

record BRDDocumentDto(
        UUID id,
        BrandDocumentType documentType,
        String documentNumber,
        String legalRepresentativeName,
        LocalDate issueDate,
        LocalDate expiryDate,
        String documentNote,
        VerificationStatus verificationStatus,
        List<BRDVerificationMediaDto> medias
) {
    public static BRDDocumentDto from(BrandDocument brandDocument) {
        return new BRDDocumentDto(
                brandDocument.getId(),
                brandDocument.getDocumentType(),
                brandDocument.getDocumentNumber(),
                brandDocument.getLegalRepresentativeName(),
                brandDocument.getIssueDate(),
                brandDocument.getExpiryDate(),
                brandDocument.getDocumentNote(),
                brandDocument.getVerificationStatus(),
                NormalizeUtil.mapList(brandDocument.getMediaList(), BRDVerificationMediaDto::from)
        );
    }
}

record BRDPrimaryCinemaDto(
        UUID id,
        String name,
        String logoUrl,
        String description,
        String hotline,
        String address,
        String provinceName,
        BigDecimal lat,
        BigDecimal lng,
        List<BRDCinemaDocDto> documents
) {
    public static BRDPrimaryCinemaDto from(Cinema cinema) {
        return new BRDPrimaryCinemaDto(
                cinema.getId(),
                cinema.getName(),
                cinema.getLogoUrl(),
                cinema.getDescription(),
                cinema.getHotline(),
                cinema.getAddress(),
                cinema.getProvinceName(),
                cinema.getLat(),
                cinema.getLng(),
                NormalizeUtil.mapList(cinema.getDocuments(), BRDCinemaDocDto::from)
        );
    }
}

record BRDCinemaDocDto(
        UUID id,
        CinemaDocumentType documentType,
        String documentNumber,
        String legalRepresentativeName,
        LocalDate issueDate,
        LocalDate expiryDate,
        VerificationStatus verificationStatus,
        String documentNote,
        List<BRDVerificationMediaDto> verificationMedias
) {
    public static BRDCinemaDocDto from(CinemaDocument cinemaDocument) {
        return new BRDCinemaDocDto(
                cinemaDocument.getId(),
                cinemaDocument.getDocumentType(),
                cinemaDocument.getDocumentNumber(),
                cinemaDocument.getLegalRepresentativeName(),
                cinemaDocument.getIssueDate(),
                cinemaDocument.getExpiryDate(),
                cinemaDocument.getVerificationStatus(),
                cinemaDocument.getDocumentNote(),
                NormalizeUtil.mapList(cinemaDocument.getMediaList(), BRDVerificationMediaDto::from)
        );
    }
}

record BRDVerificationMediaDto(
        UUID id,
        String fileUrl,
        MediaType fileType
) {
    public static BRDVerificationMediaDto from(VerificationMedia media) {
        return new BRDVerificationMediaDto(
                media.getId(),
                media.getFileUrl(),
                media.getFileType()
        );
    }
}
