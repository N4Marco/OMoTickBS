package com.n4marco.omotickbsserver.upload.controller;

import com.n4marco.omotickbsserver.shared.response.ApiResponse;
import com.n4marco.omotickbsserver.upload.service.CloudinaryService;
import com.n4marco.omotickbsserver.upload.dto.UploadSignatureResponse;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint sinh chữ ký Cloudinary để client upload trực tiếp (Direct Upload).
 * Yêu cầu user đã xác thực (Spring Security kiểm tra qua JwtAuthFilter).
 */
@RestController
@RequestMapping("/upload")
@RequiredArgsConstructor
@Validated
public class UploadController {

    /** Whitelist các folder hợp lệ để tránh upload vào đường dẫn tuỳ ý. */
    private static final String FOLDER_PATTERN = "^(brands|cinemas/kyb|movies|avatars)$";

    private final CloudinaryService cloudinaryService;

    /**
     * POST /api/v1/upload/sign?folder=brands
     *
     * <p>Trả về các tham số cần thiết để client upload file lên Cloudinary:
     * {@code cloudName, apiKey, timestamp, signature, folder}.
     *
     * @param folder thư mục Cloudinary đích (whitelist: brands, cinemas/kyb, movies, avatars)
     */
    @PostMapping("/sign")
    public ResponseEntity<ApiResponse<UploadSignatureResponse>> sign(
            @RequestParam
            @NotBlank(message = "folder không được để trống.")
            @Size(max = 50, message = "folder tối đa 50 ký tự.")
            @Pattern(regexp = FOLDER_PATTERN, message = "folder không hợp lệ.")
            String folder) {

        UploadSignatureResponse result = cloudinaryService.generateUploadSignature(folder);
        return ResponseEntity.ok(ApiResponse.success(result));
    }
}
