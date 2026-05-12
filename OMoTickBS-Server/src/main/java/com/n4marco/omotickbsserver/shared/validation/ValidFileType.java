package com.n4marco.omotickbsserver.shared.validation;

import com.n4marco.omotickbsserver.shared.entity.MediaType;
import jakarta.validation.Constraint;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Kiểm tra content-type của các file upload có thuộc các loại được phép
 * (IMAGE: image/*, PDF: application/pdf) hay không.
 * Nếu không hợp lệ sẽ throw {@link com.n4marco.omotickbsserver.shared.exception.AppException}
 * với mã lỗi {@code UNSUPPORTED_FILE_TYPE}.
 *
 * <p>Dùng trên tham số {@link org.springframework.web.multipart.MultipartFile}.
 */
@Target({ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Constraint(validatedBy = ValidFileTypeValidator.class)
public @interface ValidFileType {
    /** Các loại media được chấp nhận. Mặc định cho phép tất cả loại trong enum. */
    MediaType[] allowed() default {
            MediaType.IMAGE,
            MediaType.PDF
    };
}
