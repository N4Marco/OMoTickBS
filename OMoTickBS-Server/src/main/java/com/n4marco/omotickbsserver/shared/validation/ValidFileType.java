package com.n4marco.omotickbsserver.shared.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ValidFileTypeValidator.class) // Chỉ định class xử lý logic validation
public @interface ValidFileType {

    AllowFileType[] value() default {AllowFileType.ALL};

    String message() default "Invalid file type";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}