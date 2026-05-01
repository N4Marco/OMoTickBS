package com.n4marco.omotickbsserver.location.service;

import com.n4marco.omotickbsserver.location.dto.LocationResponse;
import com.n4marco.omotickbsserver.location.dto.NominatimResponse;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Slf4j
@Service
public class LocationService {

    public LocationResponse reverseGeocode(Double lat, Double lng) {
        RestTemplate restTemplate = new RestTemplate();
        String url = String.format("https://nominatim.openstreetmap.org/reverse?format=json&lat=%s&lon=%s&zoom=10&addressdetails=1", lat, lng);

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
