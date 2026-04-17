package com.n4marco.omotickbsserver.cinema.controller;

import com.n4marco.omotickbsserver.brand.dto.BrandResponse;
import com.n4marco.omotickbsserver.brand.dto.DocumentUploadResponse;
import com.n4marco.omotickbsserver.cinema.dto.CinemaResponse;
import com.n4marco.omotickbsserver.cinema.dto.CreateCinemaRequest;
import com.n4marco.omotickbsserver.cinema.dto.CreateCinemaResponse;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;
import com.n4marco.omotickbsserver.cinema.service.CinemaService;
import com.n4marco.omotickbsserver.shared.response.ApiResponse;
import com.n4marco.omotickbsserver.user.entity.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Endpoints quản lý rạp chiếu phim (Cinema) — sub-resource của Brand.
 */
@RestController
@RequestMapping("/brands")
@RequiredArgsConstructor
public class CinemaController {

    private final CinemaService cinemaService;

    /** POST /api/v1/cinemas/draft — Lưu thông tin cơ bản cinemas. */
    @PostMapping(value = "/{brandId}/cinemas")
    public ResponseEntity<ApiResponse<CreateCinemaResponse>> createDraft(
            @PathVariable UUID brandId,
            @Valid @RequestBody CreateCinemaRequest request,
            @AuthenticationPrincipal User currentUser) {

        CreateCinemaResponse result = cinemaService.createDraft(
                brandId, request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(result));
    }

    /**
     * POST /api/v1/brands/{cinemaId}/documents — Upload giấy tờ pháp lý (Step 3).
     *
     * <p>Multipart fields:
     * <ul>
     *   <li>{@code files} — danh sách file (ảnh hoặc PDF); có thể gửi nhiều file cùng loại (nhiều mặt).</li>
     *   <li>{@code documentTypes} — enum tương ứng mỗi file; cùng độ dài với files, có thể lặp lại.</li>
     *   <li>{@code notes[BUSINESS_REGISTRATION_CERTIFICATE]} — ghi chú tuỳ chọn per từng loại tài liệu.</li>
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
}
