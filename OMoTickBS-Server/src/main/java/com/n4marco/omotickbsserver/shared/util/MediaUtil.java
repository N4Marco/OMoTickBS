package com.n4marco.omotickbsserver.shared.util;

import com.n4marco.omotickbsserver.shared.entity.MediaType;
import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.exception.ErrorCode;
import org.springframework.web.multipart.MultipartFile;

import java.util.Set;

public class MediaUtil {

    private static final String IMAGE_PREFIX = "image/";
    private static final String PDF_CONTENT_TYPE = "application/pdf";
    private static final Set<String> IMAGE_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "gif", "bmp");

    /**
     * Xác định loại phương tiện (MediaType) dựa trên MIME type hoặc đuôi tệp tin.
     * Chỉ chấp nhận ảnh (image/*) và PDF.
     *
     * @param file Multipartfile cần resolve.
     * @return MediaType (IMAGE hoặc PDF).
     * @throws AppException Nếu định dạng tệp tin không được hỗ trợ.
     */
    public static MediaType resolveMediaType(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new AppException(ErrorCode.UNSUPPORTED_FILE_TYPE);
        }

        String contentType = file.getContentType();

        // Ưu tiên kiểm tra qua Content-Type trước
        if (contentType != null && !contentType.equalsIgnoreCase("application/octet-stream")) {
            if (contentType.startsWith(IMAGE_PREFIX)) {
                return MediaType.IMAGE;
            }
            if (PDF_CONTENT_TYPE.equalsIgnoreCase(contentType)) {
                return MediaType.PDF;
            }
        }

        // Fallback: Kiểm tra dựa trên đuôi file nếu contentType không rõ ràng (null hoặc octet-stream)
        String originalFilename = file.getOriginalFilename();
        if (originalFilename != null && originalFilename.contains(".")) {
            // Lấy phần mở rộng sau dấu chấm cuối cùng
            String extension = originalFilename.substring(originalFilename.lastIndexOf('.') + 1).toLowerCase();

            if ("pdf".equals(extension)) {
                return MediaType.PDF;
            }
            if (IMAGE_EXTENSIONS.contains(extension)) {
                return MediaType.IMAGE;
            }
        }

        // Nếu không thỏa mãn cả 2 cách trên thì ném ra Exception
        throw new AppException(ErrorCode.UNSUPPORTED_FILE_TYPE);
    }
}
