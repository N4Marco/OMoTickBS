package com.n4marco.omotickbsserver.brand.controller;

import com.n4marco.omotickbsserver.brand.dto.*;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;
import com.n4marco.omotickbsserver.brand.service.BrandKybService;
import com.n4marco.omotickbsserver.brand.entity.BrandDocumentType;
import com.n4marco.omotickbsserver.shared.validation.ValueOfEnum;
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
@RequestMapping("/brands/kyb")
@RequiredArgsConstructor
@Validated
public class BrandKybController {

    private final BrandKybService brandKybService;

    /**
     * GET /api/v1/brands/kyb/check-name
     *
     * <p> Kiểm tra tên Brand có bị trùng lặp hay không.
     */
    @GetMapping("/check-name")
    public ResponseEntity<ApiResponse<CheckNameResponse>> checkName(
            @RequestParam
            @NotBlank String name,
            @RequestParam(required = false) UUID brandId
    ) {
        return ResponseEntity.ok(ApiResponse.success(brandKybService.checkName(name, brandId)));
    }

    /**
     * GET /api/v1/brands/kyb/draft
     *
     * <p> </>Tạo mới bản nháp hồ sơ Brand (Active).
     */
    @PostMapping(value = "/draft", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<BrandResponse>> createInfoDraft(
            @Valid @ModelAttribute CreateBrandRequest request,
            @RequestPart(value = "logo", required = false) MultipartFile logo,
            @AuthenticationPrincipal User currentUser
    ) {
        BrandResponse result = brandKybService.createInfoDraft(request, currentUser, logo);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(result));
    }

    /**
     * PATCH /api/v1/brands/kyb/{brandId}/draft
     *
     * <p> </>Cập nhật thông tin Brand (Draft).
     */
    @PreAuthorize("@securityCheckService.hasCinemaPermission(#brandId,'ABC')")
    @PatchMapping(value = "/{brandId}/draft", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<BrandResponse>> updateInfoDraft(
            @PathVariable UUID brandId,
            @Valid @ModelAttribute UpdateBrandRequest request,
            @RequestPart(required = false) MultipartFile logo
    ) {
        return ResponseEntity.ok(ApiResponse.success(brandKybService.updateInfoDraft(brandId, request, logo)));
    }

    /**
     * POST /api/v1/brands/kyb/{brandId}/documents/{documentType}
     *
     * <p> Tải lên các tài liệu xác thực cho hồ sơ Brand theo từng loại.
     */
    @PreAuthorize("@securityCheckService.isBrandOwner(#brandId)")
    @PostMapping(value = "/{brandId}/documents/{documentType}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<DocumentUploadResponse>> uploadDocumentsDraft(
            @PathVariable UUID brandId,
            @PathVariable @ValueOfEnum(enumClass = BrandDocumentType.class) String documentType,
            @RequestPart(value = "new_files") List<MultipartFile> newFiles,
            @RequestParam(value = "note", required = false) String note
    ) {
        DocumentUploadResponse result = brandKybService.uploadDocumentsDraft(brandId, documentType, newFiles, note);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(result));
    }

    /**
     * PATCH /api/v1/brands/kyb/{brandId}/documents/{documentType}
     *
     * <p> Update các tài liệu xác thực cho hồ sơ Brand theo từng loại.
     */
    @PreAuthorize("@securityCheckService.isBrandOwner(#brandId)")
    @PatchMapping(value = "/{brandId}/documents/{documentType}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<DocumentUploadResponse>> updateDocumentDraft(
            @PathVariable UUID brandId,
            @PathVariable @ValueOfEnum(enumClass = BrandDocumentType.class) String documentType,
            @RequestPart(value = "new_files", required = false) List<MultipartFile> newFiles,
            @RequestParam(value = "retained_ids", required = false) List<UUID> retainedIds,
            @RequestParam(value = "deleted_ids", required = false) List<UUID> deletedIds,
            @RequestParam(value = "note", required = false) String note
    ) {
        DocumentUploadResponse result = brandKybService.updateDocumentDraft(
                brandId, documentType, newFiles, retainedIds, deletedIds, note
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(result));
    }

    /**
     * POST /api/v1/brands/kyb/{brandId}/submit
     *
     * <p> Gửi hồ sơ Brand để chờ phê duyệt.
     */
    @PreAuthorize("@securityCheckService.isBrandOwner(#brandId)")
    @PostMapping("/{brandId}/submit")
    public ResponseEntity<ApiResponse<BrandResponse>> submitBrand(@PathVariable UUID brandId) {
        BrandResponse result = brandKybService.submit(brandId);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    /**
     * GET /api/v1/brands/kyb/my-requests
     *
     * <p> Lấy danh sách toàn bộ hồ sơ Brand rút gọn của người dùng hiện tại (phân trang & lọc).
     */
    @GetMapping("/my-requests")
    public ResponseEntity<ApiResponse<Page<BrandSummaryResponse>>> getMyBrands(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) BrandStatus status,
            @AuthenticationPrincipal User currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.success(brandKybService.getMyBrands(currentUser, status, page, size)));
    }

    /**
     * PATCH /api/v1/brands/kyb/{brandId}
     *
     * <p> Cập nhật thông tin Brand (Active).
     */
    @PreAuthorize("@securityCheckService.isBrandOwner(#brandId)")
    @PatchMapping(value = "/{brandId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<BrandResponse>> updateBrand(
            @PathVariable UUID brandId,
            @Valid @ModelAttribute UpdateBrandRequest request,
            @RequestPart(required = false) MultipartFile logo
    ) {
        return ResponseEntity.ok(ApiResponse.success(brandKybService.updateBrand(brandId, request, logo)));
    }

    /**
     * GET /api/v1/brands/kyb/{brandId}
     *
     * <p> Lấy thông tin chi tiết của một Brand.
     */
    @PreAuthorize("@securityCheckService.isBrandOwner(#brandId)")
    @GetMapping("/{brandId}")
    public ResponseEntity<ApiResponse<BrandResponse>> getBrand(@PathVariable UUID brandId) {
        return ResponseEntity.ok(ApiResponse.success(brandKybService.getBrandById(brandId)));
    }
}
