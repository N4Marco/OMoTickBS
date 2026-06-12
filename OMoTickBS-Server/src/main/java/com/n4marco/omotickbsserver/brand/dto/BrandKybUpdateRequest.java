package com.n4marco.omotickbsserver.brand.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

/**
 * Dto khi member muốn update thông tin brand cơ bản của họ.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BrandKybUpdateRequest {
    
    @Size(max = 100)
    private String name;

    private String description;

    @Size(max = 20)
    private String hotline;

    private Boolean removeLogo;
    private MultipartFile logo;
}
