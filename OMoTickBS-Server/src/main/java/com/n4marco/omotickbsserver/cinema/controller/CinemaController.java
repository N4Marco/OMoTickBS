package com.n4marco.omotickbsserver.cinema.controller;

import com.n4marco.omotickbsserver.brand.dto.DocumentUploadResponse;
import com.n4marco.omotickbsserver.cinema.dto.*;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;
import com.n4marco.omotickbsserver.cinema.service.CinemaService;
import com.n4marco.omotickbsserver.shared.response.ApiResponse;
import com.n4marco.omotickbsserver.user.entity.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Endpoints quản lý rạp chiếu phim (Cinema) — sub-resource của Brand.
 *
 * <p>Endpoints công khai (Brand owner / Cinema manager) thực hiện ownership checks
 * tại service layer.<br>
 * Endpoints KYB admin yêu cầu quyền {@code KYB_APPROVE} / {@code KYB_REJECT} /
 * {@code ADMIN_KYB_READ} được cấp cho role {@code SUPER_ADMIN} qua bảng {@code permissions}.
 */
@RestController
@RequestMapping("/brands")
@RequiredArgsConstructor
public class CinemaController {

    private final CinemaService cinemaService;

    // ─── Brand-Owner / Cinema-Manager Endpoints ───────────────────────────────

    /** POST /api/v1/brands/{brandId}/cinemas — Lưu thông tin cơ bản cinema. */
    @PostMapping(value = "/{brandId}/cinemas")
    public ResponseEntity<ApiResponse<CreateCinemaResponse>> createDraft(
            @PathVariable UUID brandId,
            @Valid @RequestBody CreateCinemaRequest request,
            @AuthenticationPrincipal User currentUser) {

        CreateCinemaResponse result = cinemaService.createDraft(brandId, request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(result));
    }

    /**
     * POST /api/v1/brands/{cinemaId}/documents — Upload giấy tờ pháp lý (Step 3).
     *
     * <p>Multipart fields:
     * <ul>
     *   <li>{@code files} — danh sách file (ảnh hoặc PDF).</li>
     *   <li>{@code documentTypes} — enum tương ứng mỗi file.</li>
     *   <li>{@code notes[TYPE]} — ghi chú tuỳ chọn per loại tài liệu.</li>
     * </ul>
     */
    @PostMapping(value = "/{cinemaId}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<DocumentUploadResponse>> uploadDocuments(
            @PathVariable UUID cinemaId,
            @RequestPart("files") List<MultipartFile> files,
            @RequestParam("documentTypes") List<String> documentTypes,
            @RequestParam(required = false) Map<String, String> notes,
            @AuthenticationPrincipal User currentUser) {
        DocumentUploadResponse result = cinemaService.uploadDocuments(cinemaId, files, documentTypes, notes, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(result));
    }

    /** POST /api/v1/brands/{cinemaId}/submit — Chuyển DRAFT → PENDING. */
    @PostMapping("/{cinemaId}/submit")
    public ResponseEntity<ApiResponse<CinemaResponse>> submitCinema(
            @PathVariable UUID cinemaId,
            @AuthenticationPrincipal User currentUser) {
        CinemaResponse result = cinemaService.submitCinema(cinemaId, currentUser);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    /** GET /api/v1/brands/{brandId}/cinemas — Danh sách rạp thuộc brand. */
    @GetMapping("/{brandId}/cinemas")
    public ResponseEntity<ApiResponse<List<CinemaResponse>>> getCinemasByBrand(
            @PathVariable UUID brandId,
            @RequestParam(required = false) CinemaStatus status,
            @AuthenticationPrincipal User currentUser) {
        List<CinemaResponse> result = cinemaService.getCinemasByBrand(brandId, status, currentUser);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    // ─── Admin KYB Review Endpoints (yêu cầu permission KYB_APPROVE / KYB_REJECT / ADMIN_KYB_READ) ─

    /**
     * GET /api/v1/brands/admin/kyb?status=PENDING&page=0&size=20&sort=submittedAt,asc
     *
     * <p>Trả về danh sách Cinema KYB theo trạng thái để Super Admin review (FIFO).
     * Yêu cầu quyền {@code ADMIN_KYB_READ}.
     */
    @GetMapping("/admin/kyb")
    @PreAuthorize("hasAuthority('kyb:read')")
    public ResponseEntity<ApiResponse<Page<CinemaKybSummaryResponse>>> getKybQueue(
            @RequestParam(defaultValue = "PENDING") CinemaStatus status,
            @PageableDefault(size = 20, sort = "submittedAt", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(cinemaService.getKybQueue(status, pageable)));
    }

    /**
     * GET /api/v1/brands/admin/kyb/{cinemaId}
     *
     * <p>Trả về toàn bộ thông tin hồ sơ KYB Cinema để duyệt.
     * Yêu cầu quyền {@code ADMIN_KYB_READ}.
     */
    @GetMapping("/admin/kyb/{cinemaId}")
    @PreAuthorize("hasAuthority('kyb:read')")
    public ResponseEntity<ApiResponse<CinemaKybDetailResponse>> getKybDetail(
            @PathVariable UUID cinemaId) {
        return ResponseEntity.ok(ApiResponse.success(cinemaService.getKybDetail(cinemaId)));
    }

    /**
     * PATCH /api/v1/brands/admin/kyb/{cinemaId}/approve
     *
     * <p>Duyệt hồ sơ KYB Cinema (UC-032, nhánh 4A).
     * Yêu cầu quyền {@code KYB_APPROVE}.
     */
    @PatchMapping("/admin/kyb/{cinemaId}/approve")
    @PreAuthorize("hasAuthority('kyb:approve')")
    public ResponseEntity<ApiResponse<CinemaKybApproveResponse>> approveKyb(
            @PathVariable UUID cinemaId,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.success(cinemaService.approveKyb(cinemaId, currentUser)));
    }

    /**
     * PATCH /api/v1/brands/admin/kyb/{cinemaId}/reject
     *
     * <p>Từ chối hồ sơ KYB Cinema (UC-032, nhánh 4B).
     * Yêu cầu quyền {@code KYB_REJECT}.
     */
    @PatchMapping("/admin/kyb/{cinemaId}/reject")
    @PreAuthorize("hasAuthority('kyb:reject')")
    public ResponseEntity<ApiResponse<CinemaKybRejectResponse>> rejectKyb(
            @PathVariable UUID cinemaId,
            @Valid @RequestBody CinemaKybRejectRequest request,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.success(
                cinemaService.rejectKyb(cinemaId, request.reason(), currentUser)));
    }
}
