package com.n4marco.omotickbsserver.brand.controller;

import com.n4marco.omotickbsserver.brand.dto.*;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;
import com.n4marco.omotickbsserver.brand.service.BrandKybService;
import com.n4marco.omotickbsserver.shared.response.ApiResponse;
import com.n4marco.omotickbsserver.user.entity.User;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/brands")
@RequiredArgsConstructor
@Validated
public class BrandController {

    private final BrandKybService brandService;

    /**
     * Kiểm tra tên Brand có bị trùng lặp hay không.
     */
    @GetMapping("/check-name")
    public ResponseEntity<ApiResponse<CheckNameResponse>> checkName(
            @RequestParam
            @NotBlank(message = "name không được để trống.")
            String name,
            @RequestParam(required = false) UUID brandId
    ) {
        return ResponseEntity.ok(ApiResponse.success(brandService.checkName(name, brandId)));
    }

    /**
     * Tạo mới bản nháp hồ sơ Brand.
     */
    @PostMapping("/draft")
    public ResponseEntity<ApiResponse<BrandResponse>> createDraft(
            @Valid @RequestBody CreateBrandRequest request,
            @AuthenticationPrincipal User currentUser
    ) {
        BrandResponse result = brandService.createDraft(request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(result));
    }

    /**
     * Tải lên các tài liệu xác thực cho hồ sơ Brand theo từng loại.
     */
    @PostMapping(
            value = "/{brandId}/documents/{documentType}",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ApiResponse<DocumentUploadResponse>> uploadDocument(
            @PathVariable UUID brandId,
            @PathVariable String documentType,
            @RequestPart(value = "files", required = false) List<MultipartFile> files,
            @RequestParam(value = "existingFileUrls", required = false) List<String> existingFileUrls,
            @RequestParam(value = "note", required = false) String note,
            @AuthenticationPrincipal User currentUser
    ) {
        DocumentUploadResponse result = brandService.uploadDocument(
                brandId, documentType, files, existingFileUrls, note, currentUser
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(result));
    }

    /**
     * Gửi hồ sơ Brand để chờ phê duyệt.
     */
    @PostMapping("/{brandId}/submit")
    public ResponseEntity<ApiResponse<BrandResponse>> submitBrand(
            @PathVariable UUID brandId,
            @AuthenticationPrincipal User currentUser
    ) {
        BrandResponse result = brandService.submitBrand(brandId, currentUser);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    /**
     * Lấy danh sách toàn bộ hồ sơ Brand rút gọn của người dùng hiện tại (phân trang & lọc).
     */
    @GetMapping("/my-requests")
    public ResponseEntity<ApiResponse<Page<BrandSummaryResponse>>> getMyBrands(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) BrandStatus status,
            @AuthenticationPrincipal User currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                brandService.getMyBrands(currentUser, status, page, size))
        );
    }

    /**
     * Lấy thông tin chi tiết của một Brand.
     */
    @GetMapping("/{brandId}")
    public ResponseEntity<ApiResponse<BrandResponse>> getBrand(
            @PathVariable UUID brandId,
            @AuthenticationPrincipal User currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                brandService.getBrandById(brandId, currentUser))
        );
    }

    /**
     * Cập nhật thông tin Brand.
     */
    @PatchMapping(value = "/{brandId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<BrandResponse>> updateBrand(
            @PathVariable UUID brandId,
            @Valid @ModelAttribute UpdateBrandRequest request,
            @RequestPart(required = false) MultipartFile logo,
            @AuthenticationPrincipal User currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                brandService.updateBrand(brandId, request, logo, currentUser))
        );
    }
}
