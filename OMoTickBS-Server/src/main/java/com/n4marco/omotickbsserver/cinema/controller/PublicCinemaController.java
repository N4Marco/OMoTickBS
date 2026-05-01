package com.n4marco.omotickbsserver.cinema.controller;

import com.n4marco.omotickbsserver.cinema.dto.CinemaResponse;
import com.n4marco.omotickbsserver.cinema.service.CinemaService;
import com.n4marco.omotickbsserver.shared.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Endpoints public cho Cinema — không yêu cầu xác thực.
 */
@RestController
@RequestMapping("/cinemas")
@RequiredArgsConstructor
public class PublicCinemaController {

    private final CinemaService cinemaService;

    /** GET /api/v1/cinemas?lat={lat}&lng={lng} — Lấy danh sách rạp và sắp theo khoảng cách từ vị trí người dùng. */
    @GetMapping
    public ResponseEntity<ApiResponse<List<CinemaResponse>>> getCinemas(
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lng) {
        if (lat == null || lng == null) {
            return ResponseEntity.ok(ApiResponse.success(List.of()));
        }
        List<CinemaResponse> result = cinemaService.getActiveCinemasByCoordinates(lat, lng);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    /** GET /api/v1/cinemas/{cinemaId} — Chi tiết cinema (public). */
    @GetMapping("/{cinemaId}")
    public ResponseEntity<ApiResponse<CinemaResponse>> getCinema(
            @PathVariable UUID cinemaId) {
        CinemaResponse result = cinemaService.getCinemaById(cinemaId);
        return ResponseEntity.ok(ApiResponse.success(result));
    }
}
