package com.n4marco.omotickbsserver.brand.dto;

import com.n4marco.omotickbsserver.brand.entity.BrandDocument;
import com.n4marco.omotickbsserver.brand.entity.BrandDocumentType;
import com.n4marco.omotickbsserver.shared.entity.VerificationStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.n4marco.omotickbsserver.shared.dto.VerificationMediaDto;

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
        List<VerificationMediaDto> files
) {
    public static BrandDocumentDto from(BrandDocument doc) {
        List<VerificationMediaDto> fileList = doc.getMediaList() == null ? List.of() :
                doc.getMediaList().stream().map(VerificationMediaDto::from).toList();
        return from(doc, fileList);
    }

    public static BrandDocumentDto from(BrandDocument doc, List<VerificationMediaDto> files) {
        return new BrandDocumentDto(
                doc.getId(),
                doc.getDocumentType(),
                doc.getDocumentNumber(),
                doc.getLegalRepresentativeName(),
                doc.getIssueDate(),
                doc.getExpiryDate(),
                doc.getDocumentNote(),
                doc.getVerificationStatus(),
                files
        );
    }
}
