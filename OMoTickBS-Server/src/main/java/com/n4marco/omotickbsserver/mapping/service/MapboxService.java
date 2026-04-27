package com.n4marco.omotickbsserver.mapping.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

@Service
@RequiredArgsConstructor
@Slf4j
public class MapboxService {

    @Value("${mapbox.token}")
    private String mapboxToken;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Lấy tên Tỉnh/Thành phố dựa vào vĩ độ (lat) và kinh độ (lng) sử dụng Mapbox Reverse Geocoding API.
     */
    public String getProvinceNameFromCoordinates(double lat, double lng) {
        try {
            String url = UriComponentsBuilder.fromUriString("https://api.mapbox.com/geocoding/v5/mapbox.places/{lng},{lat}.json")
                    .queryParam("access_token", mapboxToken)
                    .queryParam("types", "region") // 'region' in Mapbox usually corresponds to Province/State
                    .queryParam("language", "vi") // Get response in Vietnamese
                    .buildAndExpand(lng, lat)
                    .toUriString();

            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                JsonNode root = objectMapper.readTree(response.getBody());
                JsonNode features = root.path("features");

                if (features.isArray() && !features.isEmpty()) {
                    JsonNode firstFeature = features.get(0);

                    return firstFeature.path("text_vi").asText(firstFeature.path("text").asText());
                }
            }
        } catch (Exception e) {
            log.error("Error fetching province from Mapbox for lat: {}, lng: {}", lat, lng, e);
            return "";
        }

        return "";
    }
}
