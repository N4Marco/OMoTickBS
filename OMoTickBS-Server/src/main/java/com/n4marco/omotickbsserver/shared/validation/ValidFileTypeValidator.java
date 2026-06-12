package com.n4marco.omotickbsserver.shared.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;
import java.util.List;

public class ValidFileTypeValidator implements ConstraintValidator<ValidFileType, MultipartFile> {

    private List<AllowFileType> allowedTypes;

    @Override
    public void initialize(ValidFileType constraintAnnotation) {
        this.allowedTypes = Arrays.asList(constraintAnnotation.value());
    }

    @Override
    public boolean isValid(MultipartFile file, ConstraintValidatorContext context) {
        if (file == null || file.isEmpty()) {
            return true;
        }

        if (allowedTypes.contains(AllowFileType.ALL)) {
            return true;
        }

        String fileContentType = file.getContentType();

        return allowedTypes.stream()
                .anyMatch(type -> type.getMimeType().equalsIgnoreCase(fileContentType));
    }
}
