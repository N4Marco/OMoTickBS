package com.n4marco.omotickbsserver.upload.service;

import com.cloudinary.Cloudinary;
import com.n4marco.omotickbsserver.shared.properties.CloudinaryProperties;
import com.n4marco.omotickbsserver.upload.dto.UploadSignatureResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * Tạo chữ ký upload Cloudinary để client upload trực tiếp (Direct Upload).
 *
 * <p>Luồng hoạt động:
 * <ol>
 *   <li>Client gọi {@code POST /upload/sign?folder=brands} → nhận signature params.</li>
 *   <li>Client POST multipart tới {@code https://api.cloudinary.com/v1_1/{cloudName}/image/upload}
 *       kèm theo: {@code file, api_key, timestamp, signature, folder}.</li>
 *   <li>Cloudinary trả về {@code secure_url} — client gửi URL này lên backend.</li>
 * </ol>
 */
@Service
@RequiredArgsConstructor
public class CloudinaryService {

    private final Cloudinary cloudinary;
    private final CloudinaryProperties cloudinaryProperties;

    /**
     * Sinh signature để client upload 1 file trực tiếp lên Cloudinary.
     *
     * @param folder thư mục Cloudinary đích (ví dụ: "brands", "cinemas/kyb")
     * @return tham số upload đã ký
     */
    public UploadSignatureResponse generateUploadSignature(String folder) {
        long timestamp = System.currentTimeMillis() / 1000;

        Map<String, Object> paramsToSign = new HashMap<>();
        paramsToSign.put("timestamp", timestamp);
        paramsToSign.put("folder", folder);

        String signature = cloudinary.apiSignRequest(paramsToSign, cloudinaryProperties.getApiSecret());

        return new UploadSignatureResponse(
                cloudinaryProperties.getCloudName(),
                cloudinaryProperties.getApiKey(),
                timestamp,
                signature,
                folder
        );
    }
}
