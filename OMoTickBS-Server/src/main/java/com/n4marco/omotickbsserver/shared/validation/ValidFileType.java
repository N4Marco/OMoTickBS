package com.n4marco.omotickbsserver.shared.validation;

import jakarta.validation.Constraint;

import java.lang.annotation.*;

@Documented
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ValidFileTypeValidator.class) // Chỉ định class xử lý logic validation
public @interface ValidFileType {

    AllowFileType[] value() default {AllowFileType.ALL};
}