package com.n4marco.omotickbsserver.brand.dto;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandDocument;
import com.n4marco.omotickbsserver.brand.entity.BrandDocumentType;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;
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
 * Dto dùng cho trường hợp customer đang tạo draft form hoặc đã gửi nhưng chưa nhận được phản hồi muốn vào xem.
 * Chỉ dùng cho draft, pending và sau khi bị reject (có rejectionMessage và status = draft)
 */
public record BrandKybOwnerResponse(
        UUID id,
        String name,
        String logoUrl,
        String description,
        String hotline,
        BrandStatus status,
        String rejectionMessage,
        OffsetDateTime submittedAt,
        OffsetDateTime createdAt,
        List<BODocumentDto> documents,
        BOPrimaryCinemaDto primaryCinema
) {
    
    public static BrandKybOwnerResponse from(Brand brandWithDocsWithMedias, Cinema primaryCinemaWithDocsWithMedias) {
        return new BrandKybOwnerResponse(
                brandWithDocsWithMedias.getId(),
                brandWithDocsWithMedias.getName(),
                brandWithDocsWithMedias.getLogoUrl(),
                brandWithDocsWithMedias.getDescription(),
                brandWithDocsWithMedias.getHotline(),
                brandWithDocsWithMedias.getStatus(),
                brandWithDocsWithMedias.getRejectionMessage(),
                brandWithDocsWithMedias.getSubmittedAt(),
                brandWithDocsWithMedias.getCreatedAt(),
                NormalizeUtil.mapList(brandWithDocsWithMedias.getDocuments(), BODocumentDto::from),
                primaryCinemaWithDocsWithMedias == null ? null : BOPrimaryCinemaDto.from(primaryCinemaWithDocsWithMedias)
        );
    }
}

record BODocumentDto(
        UUID id,
        BrandDocumentType documentType,
        String documentNumber,
        String legalRepresentativeName,
        LocalDate issueDate,
        LocalDate expiryDate,
        String documentNote,
        VerificationStatus verificationStatus,
        List<BOVerificationMediaDto> medias
) {
    public static BODocumentDto from(BrandDocument brandDocument) {
        return new BODocumentDto(
                brandDocument.getId(),
                brandDocument.getDocumentType(),
                brandDocument.getDocumentNumber(),
                brandDocument.getLegalRepresentativeName(),
                brandDocument.getIssueDate(),
                brandDocument.getExpiryDate(),
                brandDocument.getDocumentNote(),
                brandDocument.getVerificationStatus(),
                NormalizeUtil.mapList(brandDocument.getMediaList(), BOVerificationMediaDto::from)
        );
    }
}

record BOPrimaryCinemaDto(
        UUID id,
        String name,
        String logoUrl,
        String description,
        String hotline,
        String address,
        String provinceName,
        BigDecimal lat,
        BigDecimal lng,
        List<BOCinemaDocDto> documents
) {
    public static BOPrimaryCinemaDto from(Cinema cinema) {
        return new BOPrimaryCinemaDto(
                cinema.getId(),
                cinema.getName(),
                cinema.getLogoUrl(),
                cinema.getDescription(),
                cinema.getHotline(),
                cinema.getAddress(),
                cinema.getProvinceName(),
                cinema.getLat(),
                cinema.getLng(),
                NormalizeUtil.mapList(cinema.getDocuments(), BOCinemaDocDto::from)
        );
    }
}

record BOCinemaDocDto(
        UUID id,
        CinemaDocumentType documentType,
        String documentNumber,
        String legalRepresentativeName,
        LocalDate issueDate,
        LocalDate expiryDate,
        VerificationStatus verificationStatus,
        String documentNote,
        List<BOVerificationMediaDto> medias
) {
    public static BOCinemaDocDto from(CinemaDocument cinemaDocument) {
        return new BOCinemaDocDto(
                cinemaDocument.getId(),
                cinemaDocument.getDocumentType(),
                cinemaDocument.getDocumentNumber(),
                cinemaDocument.getLegalRepresentativeName(),
                cinemaDocument.getIssueDate(),
                cinemaDocument.getExpiryDate(),
                cinemaDocument.getVerificationStatus(),
                cinemaDocument.getDocumentNote(),
                NormalizeUtil.mapList(cinemaDocument.getMediaList(), BOVerificationMediaDto::from)
        );
    }
}

record BOVerificationMediaDto(
        UUID id,
        String fileUrl,
        MediaType fileType
) {
    public static BOVerificationMediaDto from(VerificationMedia media) {
        return new BOVerificationMediaDto(
                media.getId(),
                media.getFileUrl(),
                media.getFileType()
        );
    }
}
