package com.n4marco.omotickbsserver.cinema.dto;

import com.n4marco.omotickbsserver.cinema.entity.CinemaDocument;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocumentType;
import com.n4marco.omotickbsserver.shared.dto.VerificationMediaDto;
import com.n4marco.omotickbsserver.shared.entity.VerificationStatus;

import java.util.List;
import java.util.UUID;

/**
 * DTO chứa thông tin chi tiết của một tài liệu pháp lý của Cinema.
 */
public record CinemaDocumentDto(
        UUID id,
        CinemaDocumentType documentType,
        String documentNote,
        VerificationStatus verificationStatus,
        List<VerificationMediaDto> fileUrls
) {
    public static CinemaDocumentDto from(CinemaDocument doc) {
        List<VerificationMediaDto> fileList = doc.getMediaList() == null ? List.of() :
                doc.getMediaList().stream().map(VerificationMediaDto::from).toList();
        return from(doc, fileList);
    }

    public static CinemaDocumentDto from(CinemaDocument doc, List<VerificationMediaDto> fileUrls) {
        return new CinemaDocumentDto(
                doc.getId(),
                doc.getDocumentType(),
                doc.getDocumentNote(),
                doc.getVerificationStatus(),
                fileUrls
        );
    }
}
