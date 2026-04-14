package com.n4marco.omotickbsserver.brand.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

public record CreateBrandRequest(

        @NotBlank(message = "Tên thương hiệu không được để trống.")
        @Size(max = 100, message = "Tên thương hiệu tối đa 100 ký tự.")
        String name,

        @URL(message = "Logo URL không hợp lệ.")
        @Size(max = 500, message = "Logo URL tối đa 500 ký tự.")
        String logoUrl,

        String description
) {}
