package com.n4marco.omotickbsserver.shared.dto;

import com.n4marco.omotickbsserver.shared.entity.MediaType;
import com.n4marco.omotickbsserver.shared.entity.VerificationMedia;
import java.util.UUID;

public record VerificationMediaDto(
        UUID id,
        String fileUrl,
        MediaType fileType
) {
    public static VerificationMediaDto from(VerificationMedia media) {
        return new VerificationMediaDto(media.getId(), media.getFileUrl(), media.getFileType());
    }
}
