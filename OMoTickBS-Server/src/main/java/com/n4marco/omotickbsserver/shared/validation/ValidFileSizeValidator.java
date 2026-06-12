package com.n4marco.omotickbsserver.shared.validation;

import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.exception.ErrorCode;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * Validator cho {@link ValidFileSize}.
 * Hỗ trợ cả {@link MultipartFile} lẫn {@code List<MultipartFile>}.
 * Throw {@link AppException} với {@link ErrorCode#FILE_TOO_LARGE}.
 */
public class ValidFileSizeValidator implements ConstraintValidator<ValidFileSize, Object> {

    private long maxSizeBytes;

    @Override
    public void initialize(ValidFileSize annotation) {
        this.maxSizeBytes = annotation.maxSizeMB() * 1024L * 1024L;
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
        return true;
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) return;

        if (file.getSize() > maxSizeBytes) {
            throw new AppException(
                    ErrorCode.FILE_TOO_LARGE,
                    Map.of(
                            "filename", file.getOriginalFilename() != null ? file.getOriginalFilename() : "",
                            "maxSizeMB", maxSizeBytes / (1024 * 1024),
                            "actualSize", file.getSize()
                    )
            );
        }
    }
}
