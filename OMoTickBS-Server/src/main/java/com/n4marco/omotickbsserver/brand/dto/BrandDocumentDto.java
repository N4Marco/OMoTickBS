package com.n4marco.omotickbsserver.brand.dto;

import com.n4marco.omotickbsserver.brand.entity.BrandDocument;
import com.n4marco.omotickbsserver.brand.entity.BrandDocumentType;
import com.n4marco.omotickbsserver.shared.entity.VerificationMedia;
import com.n4marco.omotickbsserver.shared.entity.VerificationStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * DTO chứa thông tin chi tiết của một tài liệu pháp lý của Brand.
 */
public record BrandDocumentDto(
        UUID id,
        BrandDocumentType documentType,
        String documentNumber,
        String legalRepresentativeName,
        LocalDate issueDate,
        LocalDate expiryDate,
        String documentNote,
        VerificationStatus verificationStatus,
        List<String> fileUrls
) {
    public static BrandDocumentDto from(BrandDocument doc) {
        List<String> urls = doc.getMediaList() == null ? List.of() :
                doc.getMediaList().stream().map(VerificationMedia::getFileUrl).toList();
        return from(doc, urls);
    }

    public static BrandDocumentDto from(BrandDocument doc, List<String> fileUrls) {
        return new BrandDocumentDto(
                doc.getId(),
                doc.getDocumentType(),
                doc.getDocumentNumber(),
                doc.getLegalRepresentativeName(),
                doc.getIssueDate(),
                doc.getExpiryDate(),
                doc.getDocumentNote(),
                doc.getVerificationStatus(),
                fileUrls
        );
    }
}
