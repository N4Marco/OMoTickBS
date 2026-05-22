package com.n4marco.omotickbsserver.location.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.n4marco.omotickbsserver.location.dto.LocationResponse;
import com.n4marco.omotickbsserver.location.dto.NominatimResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

@Service
@RequiredArgsConstructor
@Slf4j
public class MapService {

    @Value("${mapbox.token}")
    private String mapboxToken;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper;

    /**
     * Lấy tên Tỉnh/Thành phố dựa vào vĩ độ (lat) và kinh độ (lng) sử dụng Mapbox Reverse Geocoding API.
     *
     * @param lat Vĩ độ
     * @param lng Kinh độ
     * @return Tên tỉnh/thành phố hoặc chuỗi rỗng nếu không tìm thấy
     */
    public String getProvinceNameFromCoordinates(double lat, double lng) {
        try {
            log.warn("-1 hp by Mapbox, careful!");
            String url = UriComponentsBuilder
                    .fromUriString("https://api.mapbox.com/geocoding/v5/mapbox.places/{lng},{lat}.json")
                    .queryParam("access_token", mapboxToken)
                    .queryParam("types", "region") // 'region' <-> Province/State
                    .queryParam("language", "vi")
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

    /**
     * Chuyển đổi toạ độ (lat, lng) thành tên tỉnh/thành phố sử dụng Nominatim API.
     *
     * @param lat Vĩ độ
     * @param lng Kinh độ
     * @return Tên tỉnh/thành phố hoặc chuỗi mặc định nếu không tìm thấy
     */
    public LocationResponse reverseGeocode(Double lat, Double lng) {
        RestTemplate restTemplate = new RestTemplate();
        String url = String.format(
                "https://nominatim.openstreetmap.org/reverse?format=json&lat=%s&lon=%s&zoom=10&addressdetails=1",
                lat,
                lng
        );

        HttpHeaders headers = new HttpHeaders();
        headers.set("User-Agent", "OMoTickBS/1.0");
        // Sử dụng Get method cho nên body là null
        HttpEntity<Void> entity = new HttpEntity<>(null, headers);

        try {
            ResponseEntity<NominatimResponse> response = restTemplate.exchange(url, HttpMethod.GET, entity, NominatimResponse.class);
            NominatimResponse body = response.getBody();

            if (body != null) {
                String displayName = body.getDisplayName();
                NominatimResponse.Address address = body.getAddress();

                String province = getProvince(displayName, address);

                return LocationResponse.from(province);
            }
        } catch (Exception e) {
            log.error("Có lỗi khi lấy tên địa điểm lat: {}, lng: {}", lat, lng, e);
        }

        return LocationResponse.from("Vị trí người dùng");
    }

    /**
     * Phân tích tên địa điểm để lấy tên tỉnh/thành phố.
     *
     * @param displayName Tên địa điểm đầy đủ
     * @param address Đối tượng Address chứa chi tiết địa chỉ
     * @return Tên tỉnh/thành phố được làm gọn
     */
    private static @NonNull String getProvince(String displayName, NominatimResponse.Address address) {
        String province = "Vị trí người dùng";

        if (displayName != null) {
            if (displayName.contains("Hồ Chí Minh")) {
                province = "TP. Hồ Chí Minh";
            } else if (displayName.contains("Hà Nội")) {
                province = "Hà Nội";
            } else if (displayName.contains("Đà Nẵng")) {
                province = "Đà Nẵng";
            } else if (displayName.contains("Hải Phòng")) {
                province = "Hải Phòng";
            } else if (displayName.contains("Cần Thơ")) {
                province = "Cần Thơ";
            } else {
                boolean found = false;
                String[] parts = displayName.split(", ");
                for (String part : parts) {
                    if (part.startsWith("Tỉnh ")) {
                        province = part.replace("Tỉnh ", "");
                        found = true;
                        break;
                    } else if (part.startsWith("Thành phố ")) {
                        province = part.replace("Thành phố ", "");
                        found = true;
                        break;
                    }
                }
                if (!found && address != null && address.getState() != null) {
                    province = address.getState().replace("Tỉnh ", "").replace("Thành phố ", "");
                }
            }
        }
        return province;
    }
}
