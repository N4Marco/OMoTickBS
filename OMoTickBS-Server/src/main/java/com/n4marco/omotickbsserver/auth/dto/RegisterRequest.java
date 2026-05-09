package com.n4marco.omotickbsserver.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Request dto khi gửi yêu cầu đăng ký tài khoản */
public record RegisterRequest(
        @NotBlank
        @Size
        String fullName,

        @NotBlank
        @Email
        @Size(max = 255)
        String email,

        @Pattern(regexp = "^(\\d{10,11})?$")
        String phoneNumber,

        @NotBlank
        @Size(min = 8, max = 128)
        String password
) {}
