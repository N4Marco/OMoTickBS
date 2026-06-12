package com.n4marco.omotickbsserver.cinema.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.n4marco.omotickbsserver.cinema.dto.CinemaCacheDto;
import com.n4marco.omotickbsserver.cinema.dto.CinemaPublicDetailResponse;
import com.n4marco.omotickbsserver.cinema.dto.CinemaPublicSummaryResponse;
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
     * Trả về chi tiết 1 cinema theo ID (public).
     *
     * @param cinemaId ID của cinema
     * @return Thông tin chi tiết của cinema
     * @throws AppException nếu không tìm thấy Cinema hoặc Cinema không ở trạng thái ACTIVE
     */
    @Transactional(readOnly = true)
    public CinemaPublicDetailResponse getCinemaById(Double lat, Double lng, UUID cinemaId) {
        CinemaCacheDto snapshotCinema = getCinemaFromCache(cinemaId);

        Double distance = (lat != null && lng != null)
                ? haversineKm(lat, lng, snapshotCinema.lat().doubleValue(), snapshotCinema.lng().doubleValue())
                : null;

        return CinemaPublicDetailResponse.from(snapshotCinema, distance);
    }

    /**
     * Lấy danh sách rạp public theo tọa độ (lat, lng).
     *
     * @param lat Vĩ độ người dùng
     * @param lng Kinh độ người dùng
     * @return Danh sách các rạp public
     */
    @Transactional(readOnly = true)
    public List<CinemaPublicSummaryResponse> getActiveCinemasByCoordinates(Double lat, Double lng) {
        String province = mapService.getProvinceNameFromCoordinates(lat, lng);
        if (province == null || province.isBlank()) {
            throw new AppException(ErrorCode.NOT_FOUND);
        }

        List<CinemaCacheDto> snapshot = getCachedPublicCinemasSnapshot();
        return snapshot.stream()
                .filter(c -> province.equals(c.provinceName()))
                .map(c -> CinemaPublicSummaryResponse.from(
                        c,
                        haversineKm(lat, lng, c.lat().doubleValue(), c.lng().doubleValue())
                ))
                .toList();
    }

    // ─── Private helper methods ──────────────────────────────────────────────────────────────

    private List<CinemaCacheDto> getCachedPublicCinemasSnapshot() {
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

        List<Cinema> snapshot = cinemaRepository.findAllByStatusWithBrand(CinemaStatus.ACTIVE);
        List<CinemaCacheDto> dtos = snapshot.stream()
                .map(CinemaCacheDto::from)
                .toList();

        try {
            redisTemplate.opsForValue().set(
                    PUBLIC_CINEMAS_CACHE_KEY,
                    objectMapper.writeValueAsString(dtos),
                    PUBLIC_CINEMAS_CACHE_TTL_MINUTES,
                    TimeUnit.MINUTES
            );
        } catch (JsonProcessingException e) {
            log.warn("Lỗi khi lấy cache danh sách rạp public, key={}", PUBLIC_CINEMAS_CACHE_KEY, e);
        }

        return dtos;
    }

    private CinemaCacheDto getCinemaFromCache(UUID cinemaId) {
        return getCachedPublicCinemasSnapshot().stream()
                .filter(cinema -> cinema.id().equals(cinemaId))
                .findFirst()
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));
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
