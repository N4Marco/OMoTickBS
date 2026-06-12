package com.n4marco.omotickbsserver.brand.dto;

import com.n4marco.omotickbsserver.brand.entity.BrandDocument;
import com.n4marco.omotickbsserver.shared.entity.MediaType;
import com.n4marco.omotickbsserver.shared.entity.VerificationMedia;
import com.n4marco.omotickbsserver.shared.util.NormalizeUtil;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Dto sau khi update 1 document cho brand.
 */
public record BrandDocKybUpdateResponse(
        String documentNumber,
        String legalRepresentativeName,
        LocalDate issueDate,
        LocalDate expiryDate,
        String documentNote,
        List<BDKUdVerificationMediaDto> medias
) {
    public static BrandDocKybUpdateResponse from(BrandDocument brandDocWithMedias) {
        return new BrandDocKybUpdateResponse(
                brandDocWithMedias.getDocumentNumber(),
                brandDocWithMedias.getLegalRepresentativeName(),
                brandDocWithMedias.getIssueDate(),
                brandDocWithMedias.getExpiryDate(),
                brandDocWithMedias.getDocumentNote(),
                NormalizeUtil.mapList(brandDocWithMedias.getMediaList(), BDKUdVerificationMediaDto::from)
        );
    }
}

record BDKUdVerificationMediaDto(
        UUID id,
        String fileUrl,
        MediaType fileType
) {
    public static BDKUdVerificationMediaDto from(VerificationMedia media) {
        return new BDKUdVerificationMediaDto(
                media.getId(),
                media.getFileUrl(),
                media.getFileType()
        );
    }
}
