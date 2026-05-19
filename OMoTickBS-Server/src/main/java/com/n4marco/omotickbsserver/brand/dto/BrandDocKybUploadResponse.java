package com.n4marco.omotickbsserver.brand.dto;

import com.n4marco.omotickbsserver.brand.entity.BrandDocument;
import com.n4marco.omotickbsserver.shared.entity.MediaType;
import com.n4marco.omotickbsserver.shared.entity.VerificationMedia;
import com.n4marco.omotickbsserver.shared.util.NormalizeUtil;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Dto sau khi upload 1 document cho brand.
 */
public record BrandDocKybUploadResponse(
        UUID documentId,
        String documentNumber,
        String legalRepresentativeName,
        LocalDate issueDate,
        LocalDate expiryDate,
        OffsetDateTime createdAt,
        String documentNote,
        String note,
        List<BDKybUlVerificationMediaDto> medias
) {

    public static BrandDocKybUploadResponse from(BrandDocument brandDoc) {
        return new BrandDocKybUploadResponse(
                brandDoc.getId(),
                brandDoc.getDocumentNumber(),
                brandDoc.getLegalRepresentativeName(),
                brandDoc.getIssueDate(),
                brandDoc.getExpiryDate(),
                brandDoc.getCreatedAt(),
                brandDoc.getDocumentNote(),
                brandDoc.getDocumentNote(),
                NormalizeUtil.mapList(brandDoc.getMediaList(),  BDKybUlVerificationMediaDto::from)
        );
    }
}

record BDKybUlVerificationMediaDto(
        UUID id,
        String fileUrl,
        MediaType fileType
) {
    public static BDKybUlVerificationMediaDto from(VerificationMedia media) {
        return new BDKybUlVerificationMediaDto(
                media.getId(),
                media.getFileUrl(),
                media.getFileType()
        );
    }
}
