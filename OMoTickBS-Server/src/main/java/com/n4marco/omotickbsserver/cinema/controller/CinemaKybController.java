package com.n4marco.omotickbsserver.cinema.controller;

import com.n4marco.omotickbsserver.brand.dto.DocumentUploadResponse;
import com.n4marco.omotickbsserver.cinema.dto.*;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocumentType;
import com.n4marco.omotickbsserver.cinema.service.CinemaKybService;
import com.n4marco.omotickbsserver.shared.response.ApiResponse;
import com.n4marco.omotickbsserver.shared.validation.ValidFileSize;
import com.n4marco.omotickbsserver.shared.validation.ValidFileType;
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
import org.springframework.web.multipart.MultipartFile;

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
    @PostMapping(value = "/{brandId}/draft")
    public ResponseEntity<ApiResponse<CreateCinemaResponse>> createInfoDraft(
            @PathVariable UUID brandId,
            @Valid @RequestBody CreateCinemaRequest request
    ) {
        CreateCinemaResponse result = cinemaKybService.createInfoDraft(brandId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(result));
    }

    /**
     * PATCH /api/v1/cinemas/kyb/{cinemaId}/draft
     *
     * <p> Cập nhật thông tin cơ bản cho rạp.
     */
    @PreAuthorize("@securityCheckService.hasCinemaPermission(#cinemaId,'cinema:update')")
    @PatchMapping(value = "/{cinemaId}/draft")
    public ResponseEntity<ApiResponse<CinemaResponse>> updateInfoDraft(
            @PathVariable UUID cinemaId,
            @Valid @RequestBody UpdateCinemaRequest request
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
    public ResponseEntity<ApiResponse<DocumentUploadResponse>> uploadDocumentsDraft(
            @PathVariable UUID cinemaId,
            @PathVariable @ValueOfEnum(enumClass = CinemaDocumentType.class) String documentType,
            @ValidFileType @ValidFileSize @RequestPart(value = "new_files") List<MultipartFile> newFiles,
            @RequestParam(value = "note", required = false) String note
    ) {
        DocumentUploadResponse result = cinemaKybService.uploadDocumentsDraft(cinemaId, documentType, newFiles, note);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(result));
    }

    /**
     * PATCH /api/v1/cinemas/kyb/{cinemaId}/documents/{documentType}
     *
     * <p> Cập nhật các tài liệu xác thực cho hồ sơ Cinema theo loại tài liệu cụ thể.
     */
    @PreAuthorize("@securityCheckService.hasCinemaPermission(#cinemaId,'cinema:update')")
    @PatchMapping(value = "/{cinemaId}/documents/{documentType}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<DocumentUploadResponse>> updateDocumentDraft(
            @PathVariable UUID cinemaId,
            @PathVariable String documentType,
            @ValidFileType @ValidFileSize @RequestPart(value = "new_files", required = false) List<MultipartFile> newFiles,
            @RequestParam(value = "retained_ids", required = false) List<UUID> retainedIds,
            @RequestParam(value = "deleted_ids", required = false) List<UUID> deletedIds,
            @RequestParam(value = "note", required = false) String note
    ) {
        DocumentUploadResponse result = cinemaKybService.updateDocumentDraft(
                cinemaId,
                documentType,
                newFiles,
                retainedIds,
                deletedIds,
                note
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
    public ResponseEntity<ApiResponse<CinemaResponse>> submit(
            @PathVariable UUID cinemaId,
            @AuthenticationPrincipal User currentUser
    ) {
        CinemaResponse result = cinemaKybService.submit(cinemaId, currentUser);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    /**
     * GET /api/v1/cinemas/kyb/{brandId}/cinemas
     *
     * <p> Danh sách rạp thuộc brand.
     */
    @PreAuthorize("@securityCheckService.hasBrandPermission(#brandId,'brand:read')")
    @GetMapping("/{brandId}/cinemas")
    public ResponseEntity<ApiResponse<List<CinemaResponse>>> getCinemasByBrand(@PathVariable UUID brandId) {
        List<CinemaResponse> result = cinemaKybService.getCinemasByBrand(brandId);
        return ResponseEntity.ok(ApiResponse.success(result));
    }
}
