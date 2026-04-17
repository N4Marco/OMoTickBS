package com.n4marco.omotickbsserver.cinema.controller;

import com.n4marco.omotickbsserver.cinema.dto.CinemaKybApproveResponse;
import com.n4marco.omotickbsserver.cinema.dto.CinemaKybDetailResponse;
import com.n4marco.omotickbsserver.cinema.dto.CinemaKybRejectRequest;
import com.n4marco.omotickbsserver.cinema.dto.CinemaKybRejectResponse;
import com.n4marco.omotickbsserver.cinema.dto.CinemaKybSummaryResponse;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;
import com.n4marco.omotickbsserver.cinema.service.AdminCinemaKybService;
import com.n4marco.omotickbsserver.shared.response.ApiResponse;
import com.n4marco.omotickbsserver.user.entity.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import org.springframework.data.domain.Pageable;
import java.util.UUID;

/**
 * Endpoints dành riêng cho Super Admin để xem và duyệt hồ sơ KYB Cinema (UC-032, BE-029).
 *
 * <p>Yêu cầu role SUPER_ADMIN trên tất cả các endpoints.
 */
@RestController
@RequestMapping("/admin/kyb")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AdminCinemaController {

    private final AdminCinemaKybService adminCinemaKybService;

    /**
     * GET /api/v1/admin/kyb?status=PENDING&page=0&size=20&sort=submittedAt,asc
     *
     * <p>Trả về danh sách Cinema KYB theo trạng thái, sắp xếp FIFO (submittedAt ASC mặc định).
     * Dùng cho review queue của Super Admin.
     */
    @GetMapping
    public ResponseEntity<ApiResponse<Page<CinemaKybSummaryResponse>>> getKybQueue(
            @RequestParam(defaultValue = "PENDING") CinemaStatus status,
            @PageableDefault(size = 20, sort = "submittedAt", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(adminCinemaKybService.getKybQueue(status, pageable)));
    }

    /**
     * GET /api/v1/admin/kyb/{cinemaId}
     *
     * <p>Trả về toàn bộ thông tin hồ sơ KYB Cinema để duyệt: thông tin rạp, brand, owner
     * và danh sách giấy tờ pháp lý kèm file URLs (Cloudinary viewer).
     */
    @GetMapping("/{cinemaId}")
    public ResponseEntity<ApiResponse<CinemaKybDetailResponse>> getKybDetail(
            @PathVariable UUID cinemaId) {
        return ResponseEntity.ok(ApiResponse.success(adminCinemaKybService.getKybDetail(cinemaId)));
    }

    /**
     * PATCH /api/v1/admin/kyb/{cinemaId}/approve
     *
     * <p>Duyệt hồ sơ KYB Cinema (UC-032, nhánh 4A):
     * <ul>
     *   <li>Cinema documents → {@code VERIFIED}</li>
     *   <li>Cinema → {@code ACTIVE}</li>
     *   <li>Ghi audit log</li>
     *   <li>Gửi thông báo qua RabbitMQ → NotificationWorker (BE-030)</li>
     * </ul>
     */
    @PatchMapping("/{cinemaId}/approve")
    public ResponseEntity<ApiResponse<CinemaKybApproveResponse>> approveKyb(
            @PathVariable UUID cinemaId,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.success(adminCinemaKybService.approveKyb(cinemaId, currentUser)));
    }

    /**
     * PATCH /api/v1/admin/kyb/{cinemaId}/reject
     *
     * <p>Từ chối hồ sơ KYB Cinema (UC-032, nhánh 4B):
     * <ul>
     *   <li>Cinema giữ nguyên {@code PENDING} để Brand Admin có thể bổ sung và nộp lại</li>
     *   <li>Cinema documents → {@code REJECTED} kèm lý do</li>
     *   <li>Ghi audit log</li>
     *   <li>Gửi thông báo qua RabbitMQ → NotificationWorker (BE-030)</li>
     * </ul>
     */
    @PatchMapping("/{cinemaId}/reject")
    public ResponseEntity<ApiResponse<CinemaKybRejectResponse>> rejectKyb(
            @PathVariable UUID cinemaId,
            @Valid @RequestBody CinemaKybRejectRequest request,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.success(
                adminCinemaKybService.rejectKyb(cinemaId, request.reason(), currentUser)));
    }
}
