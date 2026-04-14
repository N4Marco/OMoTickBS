package com.n4marco.omotickbsserver.upload.dto;

/**
 * Các tham số cần thiết để client upload file trực tiếp lên Cloudinary.
 *
 * <p>Client sử dụng response này để gọi:
 * {@code POST https://api.cloudinary.com/v1_1/{cloudName}/image/upload}
 * với form fields: {@code api_key}, {@code timestamp}, {@code signature}, {@code folder}.
 */
public record UploadSignatureResponse(
        String cloudName,
        String apiKey,
        long timestamp,
        String signature,
        String folder
) {}
