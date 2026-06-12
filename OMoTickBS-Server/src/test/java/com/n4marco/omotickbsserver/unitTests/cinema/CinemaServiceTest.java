package com.n4marco.omotickbsserver.unitTests.cinema;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.n4marco.omotickbsserver.cinema.dto.CinemaCacheDto;
import com.n4marco.omotickbsserver.cinema.dto.CinemaPublicDetailResponse;
import com.n4marco.omotickbsserver.cinema.dto.CinemaPublicSummaryResponse;
import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;
import com.n4marco.omotickbsserver.cinema.repository.CinemaRepository;
import com.n4marco.omotickbsserver.cinema.service.CinemaService;
import com.n4marco.omotickbsserver.location.service.MapService;
import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CinemaServiceTest {

    @Mock private CinemaRepository cinemaRepository;
    @Mock private MapService mapService;
    @Mock private StringRedisTemplate redisTemplate;
    @Mock private ValueOperations<String, String> valueOperations;
    @Mock private ObjectMapper objectMapper;
    @InjectMocks private CinemaService cinemaService;

    private Cinema buildCinema(UUID id, String name, String provinceName, BigDecimal lat, BigDecimal lng, CinemaStatus status) {
        return Cinema.builder()
                .id(id)
                .name(name)
                .provinceName(provinceName)
                .lat(lat)
                .lng(lng)
                .status(status)
                .address("Address of " + name)
                .hotline("19001000")
                .description("Description of " + name)
                .isPrimary(false)
                .documents(new ArrayList<>())
                .build();
    }

    @BeforeEach
    void setUp() {
        // Stub redisTemplate.opsForValue() since it's frequently used in getCachedPublicCinemasSnapshot
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Nested
    @DisplayName("getCinemaById")
    class GetCinemaByIdTests {

        @Test
        @DisplayName("tìm thấy rạp trả về thông tin chi tiết public có tính khoảng cách khi có truyền toạ độ")
        void getCinemaById_existsWithCoordinates_shouldReturnDetailWithDistance() throws Exception {
            UUID cinemaId = UUID.randomUUID();
            Cinema cinema = buildCinema(cinemaId, "Cinema A", "Ho Chi Minh City", new BigDecimal("10.762622"), new BigDecimal("106.660172"), CinemaStatus.ACTIVE);

            // Cache miss scenario
            when(valueOperations.get("public_cinemas:all")).thenReturn(null);
            when(cinemaRepository.findAllByStatusWithBrand(CinemaStatus.ACTIVE)).thenReturn(List.of(cinema));
            when(objectMapper.writeValueAsString(anyList())).thenReturn("[]");

            CinemaPublicDetailResponse response = cinemaService.getCinemaById(10.776889, 106.700806, cinemaId);

            assertThat(response).isNotNull();
            assertThat(response.cinemaId()).isEqualTo(cinemaId);
            assertThat(response.name()).isEqualTo("Cinema A");
            assertThat(response.distance()).isNotNull().isGreaterThan(0.0);

            verify(valueOperations).get("public_cinemas:all");
            verify(cinemaRepository).findAllByStatusWithBrand(CinemaStatus.ACTIVE);
            verify(valueOperations).set(eq("public_cinemas:all"), anyString(), anyLong(), any(TimeUnit.class));
        }

        @Test
        @DisplayName("tìm thấy rạp trả về thông tin chi tiết public với khoảng cách null khi toạ độ bị null")
        void getCinemaById_existsWithoutCoordinates_shouldReturnDetailWithNullDistance() throws Exception {
            UUID cinemaId = UUID.randomUUID();
            Cinema cinema = buildCinema(cinemaId, "Cinema A", "Ho Chi Minh City", new BigDecimal("10.762622"), new BigDecimal("106.660172"), CinemaStatus.ACTIVE);

            // Cache hit scenario
            when(valueOperations.get("public_cinemas:all")).thenReturn("cached_json");
            when(objectMapper.readValue(eq("cached_json"), any(TypeReference.class))).thenReturn(List.of(CinemaCacheDto.from(cinema)));

            CinemaPublicDetailResponse response = cinemaService.getCinemaById(null, null, cinemaId);

            assertThat(response).isNotNull();
            assertThat(response.cinemaId()).isEqualTo(cinemaId);
            assertThat(response.distance()).isNull();

            verify(valueOperations).get("public_cinemas:all");
            verify(objectMapper).readValue(eq("cached_json"), any(TypeReference.class));
            verifyNoInteractions(cinemaRepository);
        }

        @Test
        @DisplayName("không tìm thấy rạp trong cache hoặc DB ném AppException NOT_FOUND")
        void getCinemaById_notFound_shouldThrowNotFoundException() throws Exception {
            UUID cinemaId = UUID.randomUUID();

            when(valueOperations.get("public_cinemas:all")).thenReturn(null);
            when(cinemaRepository.findAllByStatusWithBrand(CinemaStatus.ACTIVE)).thenReturn(List.of());
            when(objectMapper.writeValueAsString(anyList())).thenReturn("[]");

            assertThatThrownBy(() -> cinemaService.getCinemaById(10.0, 106.0, cinemaId))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND));
        }
    }

    @Nested
    @DisplayName("getActiveCinemasByCoordinates")
    class GetActiveCinemasByCoordinatesTests {

        @Test
        @DisplayName("truyền toạ độ hợp lệ trả về danh sách rạp đang hoạt động lọc theo tỉnh thành cùng khoảng cách tương ứng")
        void getActiveCinemasByCoordinates_validCoordinates_shouldReturnCinemasWithDistance() throws Exception {
            Double lat = 10.776889;
            Double lng = 106.700806;
            String province = "Ho Chi Minh City";

            Cinema cinemaInHcm = buildCinema(UUID.randomUUID(), "Cinema HCM", "Ho Chi Minh City", new BigDecimal("10.762622"), new BigDecimal("106.660172"), CinemaStatus.ACTIVE);
            Cinema cinemaInHanoi = buildCinema(UUID.randomUUID(), "Cinema Hanoi", "Hanoi", new BigDecimal("21.028511"), new BigDecimal("105.804817"), CinemaStatus.ACTIVE);

            when(mapService.getProvinceNameFromCoordinates(lat, lng)).thenReturn(province);
            when(valueOperations.get("public_cinemas:all")).thenReturn(null);
            when(cinemaRepository.findAllByStatusWithBrand(CinemaStatus.ACTIVE)).thenReturn(List.of(cinemaInHcm, cinemaInHanoi));
            when(objectMapper.writeValueAsString(anyList())).thenReturn("[]");

            List<CinemaPublicSummaryResponse> response = cinemaService.getActiveCinemasByCoordinates(lat, lng);

            assertThat(response).hasSize(1);
            assertThat(response.get(0).name()).isEqualTo("Cinema HCM");
            assertThat(response.get(0).distance()).isNotNull().isGreaterThan(0.0);

            verify(mapService).getProvinceNameFromCoordinates(lat, lng);
            verify(valueOperations).get("public_cinemas:all");
        }

        @Test
        @DisplayName("không tìm thấy thông tin tỉnh thành từ toạ độ ném AppException NOT_FOUND")
        void getActiveCinemasByCoordinates_provinceNotFound_shouldThrowNotFoundException() {
            Double lat = 10.776889;
            Double lng = 106.700806;

            when(mapService.getProvinceNameFromCoordinates(lat, lng)).thenReturn(null);

            assertThatThrownBy(() -> cinemaService.getActiveCinemasByCoordinates(lat, lng))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND));

            verify(mapService).getProvinceNameFromCoordinates(lat, lng);
            verifyNoInteractions(valueOperations, cinemaRepository);
        }
    }
}
