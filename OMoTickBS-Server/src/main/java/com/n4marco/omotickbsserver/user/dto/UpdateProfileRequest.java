package com.n4marco.omotickbsserver.user.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateProfileRequest {

    @Size(min = 1, max = 100)
    private String fullName;

    @Pattern(regexp = "^$|^[0-9]{10,15}$", message = "Số điện thoại phải từ 10 đến 15 số")
    private String phone;
    
    private Boolean removeAvatar;
    private MultipartFile avatar;
}
