package com.n4marco.omotickbsserver.location.controller;

import com.n4marco.omotickbsserver.location.dto.LocationResponse;
import com.n4marco.omotickbsserver.location.service.LocationService;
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
public class LocationController {

    private final LocationService locationService;

    @GetMapping("/reverse-geocode")
    public ResponseEntity<ApiResponse<LocationResponse>> reverseGeocode(
            @RequestParam Double lat,
            @RequestParam Double lng) {
        LocationResponse result = locationService.reverseGeocode(lat, lng);
        return ResponseEntity.ok(ApiResponse.success(result));
    }
}
