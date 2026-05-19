package com.n4marco.omotickbsserver.cinema.controller;

import com.n4marco.omotickbsserver.cinema.dto.*;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;
import com.n4marco.omotickbsserver.cinema.service.AdminCinemaService;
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
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/admin/brands")
@RequiredArgsConstructor
public class AdminCinemaController {

    private final AdminCinemaService adminCinemaService;

    /**
     * GET /api/v1/admin/brands/kyb?status=PENDING&page=0&size=20&sort=submittedAt,asc
     *
     * <p>Trả về danh sách Cinema KYB theo trạng thái để Super Admin review (FIFO).
     * <p>Yêu cầu quyền {@code ADMIN_KYB_READ}.
     */
    @GetMapping("/kyb")
    @PreAuthorize("hasAuthority('kyb:read')")
    public ResponseEntity<ApiResponse<Page<CinemaReviewSummaryResponse>>> getKybQueue(
            @RequestParam(defaultValue = "PENDING") CinemaStatus status,
            @PageableDefault(size = 20, sort = "submittedAt", direction = Sort.Direction.ASC) Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResponse.success(adminCinemaService.getKybQueue(status, pageable)));
    }

    /**
     * GET /api/v1/admin/brands/kyb/{cinemaId}
     *
     * <p>Trả về toàn bộ thông tin hồ sơ KYB Cinema để duyệt.
     * <p>Yêu cầu quyền {@code ADMIN_KYB_READ}.
     */
    @GetMapping("/kyb/{cinemaId}")
    @PreAuthorize("hasAuthority('kyb:read')")
    public ResponseEntity<ApiResponse<CinemaKybOwnerDetailResponse>> getKybDetail(@PathVariable UUID cinemaId) {
        return ResponseEntity.ok(ApiResponse.success(adminCinemaService.getKybDetail(cinemaId)));
    }

    /**
     * PATCH /api/v1/admin/brands/kyb/{cinemaId}/approve
     *
     * <p>Duyệt hồ sơ KYB Cinema.
     * <p>Yêu cầu quyền {@code KYB_APPROVE}.
     */
    @PatchMapping("/kyb/{cinemaId}/approve")
    @PreAuthorize("hasAuthority('kyb:approve')")
    public ResponseEntity<ApiResponse<CinemaKybApproveResponse>> approveKyb(
            @PathVariable UUID cinemaId,
            @AuthenticationPrincipal User currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.success(adminCinemaService.approveKyb(cinemaId, currentUser)));
    }

    /**
     * PATCH /api/v1/admin/brands/kyb/{cinemaId}/reject
     *
     * <p>Từ chối hồ sơ KYB Cinema.
     * <p>Yêu cầu quyền {@code KYB_REJECT}.
     */
    @PatchMapping("/kyb/{cinemaId}/reject")
    @PreAuthorize("hasAuthority('kyb:reject')")
    public ResponseEntity<ApiResponse<CinemaKybRejectResponse>> rejectKyb(
            @PathVariable UUID cinemaId,
            @Valid @RequestBody CinemaKybRejectRequest request,
            @AuthenticationPrincipal User currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                adminCinemaService.rejectKyb(cinemaId, request.reason(), currentUser)
        ));
    }
}
