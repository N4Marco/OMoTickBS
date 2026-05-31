package com.n4marco.omotickbsserver.cinema.controller;

import com.n4marco.omotickbsserver.cinema.dto.*;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocumentType;
import com.n4marco.omotickbsserver.cinema.service.CinemaKybService;
import com.n4marco.omotickbsserver.shared.response.ApiResponse;
import com.n4marco.omotickbsserver.shared.validation.ValueOfEnum;
import com.n4marco.omotickbsserver.user.entity.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/cinemas/kyb")
@RequiredArgsConstructor
@Validated
public class CinemaKybController {

    private final CinemaKybService cinemaKybService;

    /**
     * POST /api/v1/cinemas/kyb/{brandId}/draft
     *
     * <p> Tạo mới hồ sơ rạp chiếu phim (Cinema Draft).
     */
    @PreAuthorize("@securityCheckService.hasBrandPermission(#brandId,'cinema:create')")
    @PostMapping(value = "/{brandId}/draft", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<CinemaKybCreateResponse>> createInfoDraft(
            @PathVariable UUID brandId,
            @Valid @ModelAttribute CinemaKybCreateRequest request
    ) {
        CinemaKybCreateResponse result = cinemaKybService.createInfoDraft(brandId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(result));
    }

    /**
     * PATCH /api/v1/cinemas/kyb/{cinemaId}/draft
     *
     * <p> Cập nhật thông tin cơ bản cho rạp.
     */
    @PreAuthorize("@securityCheckService.hasCinemaPermission(#cinemaId,'cinema:update')")
    @PatchMapping(value = "/{cinemaId}/draft", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<CinemaKybUpdateResponse>> updateInfoDraft(
            @PathVariable UUID cinemaId,
            @Valid @ModelAttribute CinemaKybUpdateRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.success(cinemaKybService.updateInfoDraft(cinemaId, request)));
    }

    /**
     * POST /api/v1/cinemas/kyb/{cinemaId}/documents
     *
     * <p> Tải lên các tài liệu xác thực cho hồ sơ Cinema theo từng loại.
     */
    @PreAuthorize("@securityCheckService.hasCinemaPermission(#cinemaId,'cinema:update')")
    @PostMapping(value = "/{cinemaId}/documents/{documentType}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<CinemaDocKybUploadResponse>> uploadDocumentsDraft(
            @PathVariable UUID cinemaId,
            @PathVariable @ValueOfEnum(enumClass = CinemaDocumentType.class) String documentType,
            @Valid @ModelAttribute CinemaDocKybRequest request
    ) {
        CinemaDocKybUploadResponse result = cinemaKybService.uploadDocumentsDraft(
                cinemaId,
                documentType,
                request
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(result));
    }

    /**
     * PATCH /api/v1/cinemas/kyb/{cinemaId}/documents/{documentType}
     *
     * <p> Cập nhật các tài liệu xác thực cho hồ sơ Cinema theo loại tài liệu cụ thể.
     */
    @PreAuthorize("@securityCheckService.hasCinemaPermission(#cinemaId,'cinema:update')")
    @PatchMapping(value = "/{cinemaId}/documents/{documentType}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<CinemaDocKybUpdateResponse>> updateDocumentDraft(
            @PathVariable UUID cinemaId,
            @PathVariable String documentType,
            @Valid @ModelAttribute CinemaDocKybRequest request
    ) {
        CinemaDocKybUpdateResponse result = cinemaKybService.updateDocumentDraft(
                cinemaId,
                documentType,
                request
        );
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    /**
     * POST /api/v1/cinemas/kyb/{cinemaId}/submit
     *
     * <p> Gửi hồ sơ Cinema để chờ phê duyệt.
     */
    @PreAuthorize("@securityCheckService.hasCinemaPermission(#cinemaId,'cinema:create')")
    @PostMapping("/{cinemaId}/submit")
    public ResponseEntity<ApiResponse<CinemaKybSubmitResponse>> submit(
            @PathVariable UUID cinemaId,
            @AuthenticationPrincipal User currentUser
    ) {
        CinemaKybSubmitResponse result = cinemaKybService.submit(cinemaId, currentUser);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    /**
     * GET /api/v1/cinemas/kyb/{cinemaId}/detail
     *
     * <p> Lấy chi tiết hồ sơ KYB Cinema.
     */
    @PreAuthorize("@securityCheckService.hasCinemaPermission(#cinemaId,'cinema:read')")
    @GetMapping("/{cinemaId}/detail")
    public ResponseEntity<ApiResponse<CinemaKybOwnerDetailResponse>> getCinemaKybDetail(@PathVariable UUID cinemaId) {
        CinemaKybOwnerDetailResponse result = cinemaKybService.getCinemaKybDetail(cinemaId);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    /**
     * GET /api/v1/cinemas/kyb/{brandId}/cinemas
     *
     * <p> Danh sách rạp thuộc brand.
     */
    @PreAuthorize("@securityCheckService.hasBrandPermission(#brandId,'brand:read')")
    @GetMapping("/{brandId}/cinemas")
    public ResponseEntity<ApiResponse<List<CinemaKybOwnerSummaryResponse>>> getCinemasByBrand(@PathVariable UUID brandId) {
        List<CinemaKybOwnerSummaryResponse> result = cinemaKybService.getCinemasByBrand(brandId);
        return ResponseEntity.ok(ApiResponse.success(result));
    }
}
