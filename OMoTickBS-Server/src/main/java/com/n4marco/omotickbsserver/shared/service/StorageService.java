package com.n4marco.omotickbsserver.shared.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.exception.ErrorCode;
import com.n4marco.omotickbsserver.shared.repository.VerificationMediaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class StorageService {

    public static final String CINEMA_DOCS_FOLDER = "cinemas/documents";
    public static final String BRAND_DOCS_FOLDER = "brands/documents";
    public static final String BRAND_LOGOS_FOLDER = "brands/logos";
    public static final String USER_AVATARS_FOLDER = "users/avatars";

    private final Cloudinary cloudinary;

    /**
     * Upload file trực tiếp lên Cloudinary server-side.
     *
     * @param file   file từ multipart request
     * @param folder thư mục Cloudinary đích (ví dụ: "brands/documents")
     * @return secure_url của file đã upload
     * @throws AppException nếu quá trình upload thất bại
     */
    @SuppressWarnings("unchecked")
    public String uploadFile(MultipartFile file, String folder) {
        try {
            Map<String, Object> options = ObjectUtils.asMap(
                    "folder", folder,
                    "resource_type", "auto"
            );
            Map<String, Object> result = cloudinary.uploader().upload(file.getBytes(), options);
            return (String) result.get("secure_url");
        } catch (IOException e) {
            throw new AppException(ErrorCode.UPLOAD_FAILED);
        }
    }

    /**
     * Xóa file trên Cloudinary thông qua URL.
     *
     * @param fileUrl url của file cần xóa
     */
    public void deleteFile(String fileUrl) {
        if (fileUrl == null || fileUrl.isBlank()) return;
        try {
            String publicId = extractPublicId(fileUrl);
            if (publicId != null) {
                cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
            }
        } catch (Exception e) {
            // Log lỗi nếu cần, không throw để tránh gián đoạn luồng
            log.warn("Lỗi khi xóa file trên Cloudinary: {}", fileUrl);
        }
    }

    /**
     * Trích xuất public_id từ URL của Cloudinary.
     *
     * @param fileUrl url của file trên Cloudinary
     * @return public_id của file
     */
    private String extractPublicId(String fileUrl) {
        try {
            // 1. Tách chuỗi từ đoạn "/upload/"
            String[] parts = fileUrl.split("/upload/");
            if (parts.length < 2) {
                return null;
            }

            String publicIdWithExtension = parts[1]; // Lấy phần sau /upload/

            // 2. Bỏ phần version (VD: v16234234/) nếu có
            if (publicIdWithExtension.matches("^v\\d+/.*")) {
                publicIdWithExtension = publicIdWithExtension.substring(
                        publicIdWithExtension.indexOf("/") + 1
                );
            }

            // 3. Bỏ phần đuôi mở rộng (VD: .jpg, .png)
            int lastDotIndex = publicIdWithExtension.lastIndexOf(".");
            if (lastDotIndex != -1) {
                return publicIdWithExtension.substring(0, lastDotIndex);
            }

            return publicIdWithExtension;
        } catch (Exception e) {
            return null;
        }
    }
}
