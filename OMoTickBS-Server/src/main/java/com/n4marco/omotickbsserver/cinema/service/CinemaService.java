package com.n4marco.omotickbsserver.cinema.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.n4marco.omotickbsserver.cinema.dto.CinemaResponse;
import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;
import com.n4marco.omotickbsserver.cinema.repository.CinemaRepository;
import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.exception.ErrorCode;
import com.n4marco.omotickbsserver.location.service.MapService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class CinemaService {

    private static final String PUBLIC_CINEMAS_CACHE_KEY = "public_cinemas:all";
    private static final long   PUBLIC_CINEMAS_CACHE_TTL_MINUTES = 5L;

    private final CinemaRepository cinemaRepository;
    private final MapService mapService;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    /**
     * Trả về danh sách rạp thuộc brand.
     *
     * @param brandId ID của brand
     * @return Danh sách các rạp thuộc brand
     * @throws AppException nếu không tìm thấy Brand
     */
    @Transactional(readOnly = true)
    public List<CinemaResponse> getCinemasByBrand(UUID brandId) {
        List<Cinema> cinemas =  cinemaRepository.findAllByBrand_BrandIdAndStatusNot(brandId, CinemaStatus.DRAFT);

        return cinemas.stream().map(CinemaResponse::from).toList();
    }

    /**
     * Trả về chi tiết 1 cinema theo ID (public).
     * Chỉ trả về cinema ở trạng thái ACTIVE để tránh lộ dữ liệu onboarding nội bộ.
     * Các trạng thái không public (DRAFT, PENDING, SUSPENDED, CLOSED, MAINTENANCE)
     * đều trả về 404 — không phân biệt "tồn tại nhưng không được xem" — để
     * ngăn enumeration oracle qua UUID.
     *
     * @param cinemaId ID của cinema
     * @return Thông tin chi tiết của cinema
     * @throws AppException nếu không tìm thấy Cinema hoặc Cinema không ở trạng thái ACTIVE
     */
    @Transactional(readOnly = true)
    public CinemaResponse getCinemaById(UUID cinemaId) {
        Cinema cinema = cinemaRepository.findById(cinemaId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));

        if (cinema.getStatus() != CinemaStatus.ACTIVE) {
            throw new AppException(ErrorCode.NOT_FOUND);
        }

        return CinemaResponse.from(cinema);
    }

    /**
     * Lấy danh sách rạp public theo tọa độ (lat, lng).
     * Dùng 1 key Redis chứa snapshot toàn bộ rạp ACTIVE, sau đó tính khoảng cách
     * bằng Haversine theo lat/lng người dùng và sắp xếp gần -> xa.
     *
     * @param lat Vĩ độ người dùng
     * @param lng Kinh độ người dùng
     * @return Danh sách các rạp public được sắp xếp theo khoảng cách
     */
    @Transactional(readOnly = true)
    public List<CinemaResponse> getActiveCinemasByCoordinates(Double lat, Double lng) {
        if (lat == null || lng == null) {
            return List.of();
        }

        String province = mapService.getProvinceNameFromCoordinates(lat, lng);
        if (province == null || province.isBlank()) {
            return List.of();
        }

        List<CinemaResponse> snapshot = getCachedPublicCinemasSnapshot();
        return snapshot.stream()
                .filter(c -> province.equals(c.provinceName()))
                .map(c -> Map.entry(c,
                        haversineKm(lat, lng, c.lat().doubleValue(), c.longitude().doubleValue())))
                .sorted(Comparator.comparingDouble(Map.Entry::getValue))
                .map(Map.Entry::getKey)
                .toList();
    }

    // ─── Các hàm tiện ích ──────────────────────────────────────────────────────────────

    private List<CinemaResponse> getCachedPublicCinemasSnapshot() {
        String cachedValue = redisTemplate.opsForValue().get(PUBLIC_CINEMAS_CACHE_KEY);
        if (cachedValue != null) {
            try {
                return objectMapper.readValue(
                        cachedValue,
                        new TypeReference<>() {}
                );
            } catch (JsonProcessingException e) {
                log.warn("Lỗi khi lấy cache danh sách rạp public, key={}", PUBLIC_CINEMAS_CACHE_KEY, e);
            }
        }

        List<CinemaResponse> snapshot = cinemaRepository.findAllByStatusWithBrand(CinemaStatus.ACTIVE)
                .stream()
                .map(CinemaResponse::from)
                .toList();

        try {
            redisTemplate.opsForValue().set(
                    PUBLIC_CINEMAS_CACHE_KEY,
                    objectMapper.writeValueAsString(snapshot),
                    PUBLIC_CINEMAS_CACHE_TTL_MINUTES,
                    TimeUnit.MINUTES
            );
        } catch (JsonProcessingException e) {
            log.warn("Lỗi khi lấy cache danh sách rạp public, key={}", PUBLIC_CINEMAS_CACHE_KEY, e);
        }

        return snapshot;
    }

    private double haversineKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return 6371.0d * c;
    }
}
