package com.n4marco.omotickbsserver.brand.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

/**
 * Dto cho tạo draft brand của member.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BrandKybCreateRequest {
    @NotBlank
    @Size(max = 100)
    private String name;

    private String description;

    @Size(max = 20)
    private String hotline;

    private MultipartFile logo;
}
