package com.n4marco.omotickbsserver.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(

        @NotBlank(message = "Họ tên không được để trống.")
        @Size(max = 100, message = "Họ tên tối đa 100 ký tự.")
        String fullName,

        @NotBlank(message = "Email không được để trống.")
        @Email(message = "Email không hợp lệ.")
        @Size(max = 255, message = "Email tối đa 255 ký tự.")
        String email,

        @Pattern(regexp = "^(\\d{10,11})?$", message = "Số điện thoại phải có 10–11 chữ số.")
        String phoneNumber,

        @NotBlank(message = "Mật khẩu không được để trống.")
        @Size(min = 8, max = 128, message = "Mật khẩu phải từ 8 đến 128 ký tự.")
        String password
) {}
