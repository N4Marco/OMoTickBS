package com.n4marco.omotickbsserver.cinema.controller;

import com.n4marco.omotickbsserver.cinema.dto.CinemaResponse;
import com.n4marco.omotickbsserver.cinema.service.CinemaService;
import com.n4marco.omotickbsserver.shared.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Endpoints public cho Cinema — không yêu cầu xác thực.
 */
@RestController
@RequestMapping("/cinemas")
@RequiredArgsConstructor
public class PublicCinemaController {

    private final CinemaService cinemaService;

    /** GET /api/v1/cinemas/{cinemaId} — Chi tiết cinema (public). */
    @GetMapping("/{cinemaId}")
    public ResponseEntity<ApiResponse<CinemaResponse>> getCinema(
            @PathVariable UUID cinemaId) {
        CinemaResponse result = cinemaService.getCinemaById(cinemaId);
        return ResponseEntity.ok(ApiResponse.success(result));
    }
}
