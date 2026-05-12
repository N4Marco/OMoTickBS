package com.n4marco.omotickbsserver.shared.validation;

import com.n4marco.omotickbsserver.shared.entity.MediaType;
import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.exception.ErrorCode;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Validator cho {@link ValidFileType}.
 * Hỗ trợ cả {@link MultipartFile} lẫn {@code List<MultipartFile>}.
 * Throw {@link AppException} với {@link ErrorCode#UNSUPPORTED_FILE_TYPE}.
 */
public class ValidFileTypeValidator implements ConstraintValidator<ValidFileType, Object> {

    /** Content-type prefix được map từ MediaType.IMAGE */
    private static final String IMAGE_PREFIX = "image/";
    /** Content-type của PDF */
    private static final String PDF_CONTENT_TYPE = "application/pdf";

    private Set<MediaType> allowed;

    @Override
    public void initialize(ValidFileType annotation) {
        allowed = Set.copyOf(Arrays.asList(annotation.allowed()));
    }

    @Override
    public boolean isValid(Object value, ConstraintValidatorContext context) {
        if (value == null) return true;

        if (value instanceof MultipartFile file) {
            validateFile(file);
        } else if (value instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof MultipartFile file) {
                    validateFile(file);
                }
            }
        }
        // Nếu không phải MultipartFile thì bỏ qua (không validate)
        return true;
    }

    // -----------------------------------------------------------------------

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) return;

        String contentType = file.getContentType();
        if (!isAllowed(contentType)) {
            throw new AppException(
                    ErrorCode.UNSUPPORTED_FILE_TYPE,
                    Map.of("filename", file.getOriginalFilename() != null ? file.getOriginalFilename() : "",
                           "contentType", contentType != null ? contentType : "")
            );
        }
    }

    private boolean isAllowed(String contentType) {
        if (contentType == null) return false;
        for (MediaType type : allowed) {
            if (type == MediaType.IMAGE && contentType.startsWith(IMAGE_PREFIX)) return true;
            if (type == MediaType.PDF && PDF_CONTENT_TYPE.equalsIgnoreCase(contentType)) return true;
        }
        return false;
    }
}
