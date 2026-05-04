package com.n4marco.omotickbsserver.upload.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CloudinaryService {

    private final Cloudinary cloudinary;

    /**
     * Upload file trực tiếp lên Cloudinary server-side.
     *
     * @param file   file từ multipart request
     * @param folder thư mục Cloudinary đích (ví dụ: "brands/documents")
     * @return secure_url của file đã upload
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
            throw new AppException(ErrorCode.UPLOAD_FAILED,
                    "Không thể upload file '" + file.getOriginalFilename() + "': " + e.getMessage());
        }
    }
}
