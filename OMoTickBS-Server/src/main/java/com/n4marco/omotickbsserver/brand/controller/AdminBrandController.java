package com.n4marco.omotickbsserver.brand.controller;

import com.n4marco.omotickbsserver.brand.dto.*;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;
import com.n4marco.omotickbsserver.brand.service.AdminBrandService;
import com.n4marco.omotickbsserver.shared.response.ApiResponse;
import com.n4marco.omotickbsserver.user.entity.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/admin/brands")
@RequiredArgsConstructor
@Validated
public class AdminBrandController {

    private final AdminBrandService adminBrandService;

    /**
     * GET /api/v1/brands/admin/review?status=PENDING&page=0&size=20&sort=createdAt,asc
     *
     * <p>Trả về danh sách Brand theo trạng thái để Super Admin review (FIFO).
     * Yêu cầu quyền {@code ADMIN_BRAND_READ}.
     */
    @GetMapping("/review")
    @PreAuthorize("hasAuthority('brand:read')")
    public ResponseEntity<ApiResponse<Page<BrandReviewSummaryResponse>>> getAdminReviewQueue(
            @RequestParam(defaultValue = "PENDING") BrandStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(
                adminBrandService.getReviewQueue(status, pageable))
        );
    }

    /**
     * GET /api/v1/brands/admin/review/{brandId}
     *
     * <p>Trả về toàn bộ thông tin hồ sơ Brand để duyệt.
     * Yêu cầu quyền {@code ADMIN_BRAND_READ}.
     */
    @GetMapping("/review/{brandId}")
    @PreAuthorize("hasAuthority('brand:read')")
    public ResponseEntity<ApiResponse<BrandReviewDetailResponse>> getAdminReviewDetail(
            @PathVariable UUID brandId) {
        return ResponseEntity.ok(ApiResponse.success(
                adminBrandService.getBrandReviewDetail(brandId))
        );
    }

    /**
     * PATCH /api/v1/brands/admin/review/{brandId}/approve
     *
     * <p>Duyệt hồ sơ Brand.
     * Yêu cầu quyền {@code BRAND_APPROVE}.
     */
    @PatchMapping("/review/{brandId}/approve")
    @PreAuthorize("hasAuthority('brand:approve')")
    public ResponseEntity<ApiResponse<BrandApproveResponse>> approveBrand(
            @PathVariable UUID brandId,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.success(
                adminBrandService.approveBrand(brandId, currentUser))
        );
    }

    /**
     * PATCH /api/v1/brands/admin/review/{brandId}/reject
     *
     * <p>Từ chối hồ sơ Brand.
     * Yêu cầu quyền {@code BRAND_REJECT}.
     */
    @PatchMapping("/review/{brandId}/reject")
    @PreAuthorize("hasAuthority('brand:reject')")
    public ResponseEntity<ApiResponse<BrandRejectResponse>> rejectBrand(
            @PathVariable UUID brandId,
            @Valid @RequestBody BrandRejectRequest request,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.success(
                adminBrandService.rejectBrand(brandId, request.reason(), currentUser))
        );
    }
}
