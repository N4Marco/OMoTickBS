package com.n4marco.omotickbsserver.shared.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Kiểm tra dung lượng của các file upload.
 * Nếu vượt quá maxSizeMB sẽ throw AppException với mã lỗi FILE_TOO_LARGE, mặc định là 5.
 *
 * <p>Dùng trên tham số MultipartFile hoặc List&lt;MultipartFile&gt;.
 */
@Target({ElementType.PARAMETER, ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Constraint(validatedBy = ValidFileSizeValidator.class)
public @interface ValidFileSize {

    int maxSizeMB() default 5;

    String message() default "Invalid file size";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
