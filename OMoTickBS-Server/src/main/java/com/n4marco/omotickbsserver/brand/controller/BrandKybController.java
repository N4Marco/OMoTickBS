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
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/brands")
@RequiredArgsConstructor
@Validated
public class BrandKybController {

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
        BrandResponse result = brandService.createInfoDraft(request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(result));
    }

    /**
     * Tải lên các tài liệu xác thực cho hồ sơ Brand theo từng loại.
     */
    @PreAuthorize("@securityCheckService.isBrandOwner(#brandId)")
    @PostMapping(value = "/{brandId}/documents/{documentType}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<DocumentUploadResponse>> uploadDocumentsDraft(
            @PathVariable UUID brandId,
            @PathVariable String documentType,
            @RequestPart(value = "new_files") List<MultipartFile> newFiles,
            @RequestParam(value = "note", required = false) String note
    ) {
        DocumentUploadResponse result = brandService.uploadDocumentsDraft(
                brandId, documentType, newFiles, note
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(result));
    }

    @PreAuthorize("@securityCheckService.isBrandOwner(#brandId)")
    @PatchMapping(
            value = "/{brandId}/documents/{documentType}",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ApiResponse<DocumentUploadResponse>> updateDocumentDraft(
            @PathVariable UUID brandId,
            @PathVariable String documentType,
            @RequestPart(value = "new_files", required = false) List<MultipartFile> newFiles,
            @RequestParam(value = "retained_ids", required = false) List<UUID> retainedIds,
            @RequestParam(value = "deleted_ids", required = false) List<UUID> deletedIds,
            @RequestParam(value = "note", required = false) String note
    ) {
        DocumentUploadResponse result = brandService.updateDocumentDraft(
                brandId, documentType, newFiles, retainedIds, deletedIds, note
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(result));
    }

    /**
     * Gửi hồ sơ Brand để chờ phê duyệt.
     */
    @PreAuthorize("@securityCheckService.isBrandOwner(#brandId)")
    @PostMapping("/{brandId}/submit")
    public ResponseEntity<ApiResponse<BrandResponse>> submitBrand(@PathVariable UUID brandId) {
        BrandResponse result = brandService.submit(brandId);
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
        return ResponseEntity.ok(ApiResponse.success(brandService.getMyBrands(currentUser, status, page, size)));
    }

    /**
     * Lấy thông tin chi tiết của một Brand.
     */
    @PreAuthorize("@securityCheckService.isBrandOwner(#brandId)")
    @GetMapping("/{brandId}")
    public ResponseEntity<ApiResponse<BrandResponse>> getBrand(@PathVariable UUID brandId) {
        return ResponseEntity.ok(ApiResponse.success(brandService.getBrandById(brandId)));
    }

    /**
     * Cập nhật thông tin Brand (Draft).
     */
    @PreAuthorize("@securityCheckService.isBrandOwner(#brandId)")
    @PatchMapping(value = "/{brandId}/draft", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<BrandResponse>> updateInfoDraft(
            @PathVariable UUID brandId,
            @Valid @ModelAttribute UpdateBrandRequest request,
            @RequestPart(required = false) MultipartFile logo
    ) {
        return ResponseEntity.ok(ApiResponse.success(brandService.updateInfoDraft(brandId, request, logo)));
    }

    /**
     * Cập nhật thông tin Brand (Active).
     */
    @PreAuthorize("@securityCheckService.isBrandOwner(#brandId)")
    @PatchMapping(value = "/{brandId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<BrandResponse>> updateBrand(
            @PathVariable UUID brandId,
            @Valid @ModelAttribute UpdateBrandRequest request,
            @RequestPart(required = false) MultipartFile logo
    ) {
        return ResponseEntity.ok(ApiResponse.success(brandService.updateBrand(brandId, request, logo)));
    }
}
