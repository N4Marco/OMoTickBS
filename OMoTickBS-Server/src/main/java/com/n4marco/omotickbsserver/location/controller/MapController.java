package com.n4marco.omotickbsserver.location.controller;

import com.n4marco.omotickbsserver.location.dto.LocationResponse;
import com.n4marco.omotickbsserver.location.service.MapService;
import com.n4marco.omotickbsserver.shared.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/locations")
@RequiredArgsConstructor
public class MapController {

    private final MapService mapService;

    /**
     * GET /api/v1/locations/reverse-geocode
     *
     * <p> Lấy thông tin vị trí dựa trên toạ độ lat, lng.
     */
    @GetMapping("/reverse-geocode")
    public ResponseEntity<ApiResponse<LocationResponse>> reverseGeocode(
            @RequestParam Double lat,
            @RequestParam Double lng) {
        LocationResponse result = mapService.reverseGeocode(lat, lng);
        return ResponseEntity.ok(ApiResponse.success(result));
    }
}
