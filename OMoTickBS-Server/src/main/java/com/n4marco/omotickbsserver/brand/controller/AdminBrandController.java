package com.n4marco.omotickbsserver.brand.controller;

import com.n4marco.omotickbsserver.brand.dto.BrandApproveResponse;
import com.n4marco.omotickbsserver.brand.dto.BrandRejectRequest;
import com.n4marco.omotickbsserver.brand.dto.BrandRejectResponse;
import com.n4marco.omotickbsserver.brand.dto.BrandReviewDetailResponse;
import com.n4marco.omotickbsserver.brand.dto.BrandReviewSummaryResponse;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;
import com.n4marco.omotickbsserver.brand.service.AdminBrandService;
import com.n4marco.omotickbsserver.shared.response.ApiResponse;
import com.n4marco.omotickbsserver.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;

/**
 * Endpoints dành riêng cho Super Admin để xem và duyệt hồ sơ đăng ký Brand (UC-035).
 *
 * <p>Yêu cầu role SUPER_ADMIN trên tất cả các endpoints.
 */
@RestController
@RequestMapping("/admin/brands")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AdminBrandController {

    private final AdminBrandService adminBrandService;

    /**
     * GET /api/v1/admin/brands?status=PENDING&page=0&size=20&sort=createdAt,asc
     *
     * <p>Trả về danh sách Brand theo trạng thái, sắp xếp FIFO (createdAt ASC mặc định).
     * Dùng cho review queue của Super Admin.
     */
    @GetMapping
    public ResponseEntity<ApiResponse<Page<BrandReviewSummaryResponse>>> getReviewQueue(
            @RequestParam(defaultValue = "PENDING") BrandStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(adminBrandService.getReviewQueue(status, pageable)));
    }

    /**
     * GET /api/v1/admin/brands/{brandId}
     *
     * <p>Trả về toàn bộ thông tin hồ sơ brand để duyệt: thông tin brand, danh sách
     * giấy tờ pháp lý brand, rạp chính và danh sách giấy tờ pháp lý rạp chính.
     */
    @GetMapping("/{brandId}")
    public ResponseEntity<ApiResponse<BrandReviewDetailResponse>> getBrandReviewDetail(
            @PathVariable UUID brandId) {
        return ResponseEntity.ok(ApiResponse.success(adminBrandService.getBrandReviewDetail(brandId)));
    }

    /**
     * PATCH /api/v1/admin/brands/{brandId}/approve
     *
     * <p>Duyệt hồ sơ Brand (UC-035, nhánh 4A):
     * <ul>
     *   <li>Brand → {@code ACTIVE}</li>
     *   <li>Primary cinema → {@code ACTIVE}</li>
     *   <li>owner_id được gán thêm role {@code BRAND_ADMIN} scoped theo brand</li>
     *   <li>Gửi thông báo qua RabbitMQ → NotificationWorker (BE-030)</li>
     * </ul>
     */
    @PatchMapping("/{brandId}/approve")
    public ResponseEntity<ApiResponse<BrandApproveResponse>> approveBrand(
            @PathVariable UUID brandId,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.success(adminBrandService.approveBrand(brandId, currentUser)));
    }

    /**
     * PATCH /api/v1/admin/brands/{brandId}/reject
     *
     * <p>Từ chối hồ sơ Brand (UC-035, nhánh 4B):
     * <ul>
     *   <li>Brand giữ nguyên {@code PENDING} để đối tác có thể bổ sung và nộp lại</li>
     *   <li>Brand documents → {@code REJECTED} kèm lý do</li>
     *   <li>Gửi thông báo qua RabbitMQ → NotificationWorker (BE-030)</li>
     * </ul>
     */
    @PatchMapping("/{brandId}/reject")
    public ResponseEntity<ApiResponse<BrandRejectResponse>> rejectBrand(
            @PathVariable UUID brandId,
            @Valid @RequestBody BrandRejectRequest request,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.success(
                adminBrandService.rejectBrand(brandId, request.reason(), currentUser)));
    }
}
