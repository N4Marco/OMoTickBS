package com.n4marco.omotickbsserver.shared.util;

import com.n4marco.omotickbsserver.shared.entity.MediaType;
import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.exception.ErrorCode;

/**
 * Lớp tiện ích xử lý các tác vụ liên quan đến tệp tin và phương tiện (Media).
 */
public class MediaUtil {

    /**
     * Xác định loại phương tiện (MediaType) dựa trên MIME type hoặc đuôi tệp tin.
     * Chỉ chấp nhận ảnh (image/*) và PDF.
     *
     * @param originalFilename Tên tệp tin gốc kèm phần mở rộng.
     * @param contentType MIME type của tệp tin.
     * @return MediaType (IMAGE hoặc PDF).
     * @throws AppException Nếu định dạng tệp tin không được hỗ trợ.
     */
    public static MediaType resolveMediaType(String originalFilename, String contentType) {
        if (contentType != null) {
            if (contentType.startsWith("image/")) {
                return MediaType.IMAGE;
            }
            if (contentType.equals("application/pdf")) {
                return MediaType.PDF;
            }
        }

        // Kiểm tra dựa trên phần mở rộng nếu không xác định được qua contentType
        if (originalFilename != null) {
            String lower = originalFilename.toLowerCase();
            if (lower.endsWith(".pdf")) {
                return MediaType.PDF;
            }
            if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")
                    || lower.endsWith(".png") || lower.endsWith(".webp")
                    || lower.endsWith(".gif") || lower.endsWith(".bmp")) {
                return MediaType.IMAGE;
            }
        }

        throw new AppException(ErrorCode.UNSUPPORTED_FILE_TYPE,
                "Định dạng file không được hỗ trợ. Chỉ chấp nhận ảnh (JPG, PNG, ...) và PDF.");
    }
}
