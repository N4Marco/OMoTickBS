package com.n4marco.omotickbsserver.brand.controller;

import com.n4marco.omotickbsserver.brand.dto.BrandResponse;
import com.n4marco.omotickbsserver.brand.dto.CheckNameResponse;
import com.n4marco.omotickbsserver.brand.dto.CreateBrandRequest;
import com.n4marco.omotickbsserver.brand.dto.DocumentUploadResponse;
import com.n4marco.omotickbsserver.brand.dto.UpdateBrandRequest;
import com.n4marco.omotickbsserver.brand.service.BrandService;
import com.n4marco.omotickbsserver.shared.response.ApiResponse;
import com.n4marco.omotickbsserver.user.entity.User;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/brands")
@RequiredArgsConstructor
@Validated
public class BrandController {

    private final BrandService brandService;

    /** GET /api/v1/brands/check-name?name={name} — Kiểm tra tên brand đã tồn tại chưa (gọi onBlur). */
    @GetMapping("/check-name")
    public ResponseEntity<ApiResponse<CheckNameResponse>> checkName(
            @RequestParam
            @NotBlank(message = "name không được để trống.")
            String name) {
        return ResponseEntity.ok(ApiResponse.success(brandService.checkName(name)));
    }

    /** POST /api/v1/brands/draft — Lưu thông tin cơ bản brand (Step 2 onboarding). */
    @PostMapping("/draft")
    public ResponseEntity<ApiResponse<BrandResponse>> createDraft(
            @Valid @RequestBody CreateBrandRequest request,
            @AuthenticationPrincipal User currentUser) {
        BrandResponse result = brandService.createDraft(request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(result));
    }

    /**
     * POST /api/v1/brands/{brandId}/documents — Upload giấy tờ pháp lý (Step 3).
     *
     * <p>Multipart fields:
     * <ul>
     *   <li>{@code files} — danh sách file (ảnh hoặc PDF); có thể gửi nhiều file cùng loại (nhiều mặt).</li>
     *   <li>{@code documentTypes} — enum tương ứng mỗi file; cùng độ dài với files, có thể lặp lại.</li>
     *   <li>{@code notes[BUSINESS_REGISTRATION_CERTIFICATE]} — ghi chú tuỳ chọn per từng loại tài liệu.</li>
     * </ul>
     */
    @PostMapping(value = "/{brandId}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<DocumentUploadResponse>> uploadDocuments(
            @PathVariable UUID brandId,
            @RequestPart("files") List<MultipartFile> files,
            @RequestParam("documentTypes") List<String> documentTypes,
            @RequestParam(required = false) Map<String, String> notes,
            @AuthenticationPrincipal User currentUser) {
        DocumentUploadResponse result = brandService.uploadDocuments(brandId, files, documentTypes, notes, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(result));
    }

    /** POST /api/v1/brands/{brandId}/submit — Chuyển DRAFT → PENDING (Step 5 onboarding). */
    @PostMapping("/{brandId}/submit")
    public ResponseEntity<ApiResponse<BrandResponse>> submitBrand(
            @PathVariable UUID brandId,
            @AuthenticationPrincipal User currentUser) {
        BrandResponse result = brandService.submitBrand(brandId, currentUser);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    /** GET /api/v1/brands/{brandId} — Xem thông tin brand (chỉ owner hoặc SUPER_ADMIN). */
    @GetMapping("/{brandId}")
    public ResponseEntity<ApiResponse<BrandResponse>> getBrand(
            @PathVariable UUID brandId,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.success(brandService.getBrandById(brandId, currentUser)));
    }

    /**
     * PATCH /api/v1/brands/{brandId} — Cập nhật thông tin brand (partial update, multipart).
     *
     * <p>Form fields:
     * <ul>
     *   <li>{@code name} — tên brand mới (tuỳ chọn).</li>
     *   <li>{@code description} — mô tả mới (tuỳ chọn).</li>
     *   <li>{@code logo} — file logo mới (ảnh, tuỳ chọn); upload lên Cloudinary.</li>
     * </ul>
     */
    @PatchMapping(value = "/{brandId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<BrandResponse>> updateBrand(
            @PathVariable UUID brandId,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String description,
            @RequestPart(required = false) MultipartFile logo,
            @AuthenticationPrincipal User currentUser) {
        UpdateBrandRequest request = new UpdateBrandRequest(name, description);
        return ResponseEntity.ok(ApiResponse.success(brandService.updateBrand(brandId, request, logo, currentUser)));
    }
}

