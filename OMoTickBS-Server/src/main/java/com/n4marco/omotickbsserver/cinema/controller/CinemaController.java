package com.n4marco.omotickbsserver.cinema.controller;

import com.n4marco.omotickbsserver.cinema.dto.CinemaPublicDetailResponse;
import com.n4marco.omotickbsserver.cinema.dto.CinemaPublicSummaryResponse;
import com.n4marco.omotickbsserver.cinema.service.CinemaService;
import com.n4marco.omotickbsserver.shared.response.ApiResponse;

import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/cinemas")
@RequiredArgsConstructor
public class CinemaController {

    private final CinemaService cinemaService;

    /**
     * GET /api/v1/cinemas?lat={lat}&lng={lng}
     *
     * <p> Lấy danh sách rạp và sắp theo khoảng cách từ vị trí người dùng.
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<CinemaPublicSummaryResponse>>> getCinemas(
            @RequestParam @NotNull Double lat,
            @RequestParam @NotNull Double lng
    ) {
        List<CinemaPublicSummaryResponse> result = cinemaService.getActiveCinemasByCoordinates(lat, lng);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    /**
     * GET /api/v1/cinemas/{cinemaId}
     *
     * <p> Chi tiết cinema.
     */
    @GetMapping("/{cinemaId}")
    public ResponseEntity<ApiResponse<CinemaPublicDetailResponse>> getCinema(
            @PathVariable UUID cinemaId,
            @RequestParam @NotNull Double lat,
            @RequestParam @NotNull Double lng
    ) {
        CinemaPublicDetailResponse result = cinemaService.getCinemaById(lat, lng, cinemaId);
        return ResponseEntity.ok(ApiResponse.success(result));
    }
}
