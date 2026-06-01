package com.n4marco.omotickbsserver.unitTests.cinema;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;
import com.n4marco.omotickbsserver.cinema.dto.*;
import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocument;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;
import com.n4marco.omotickbsserver.cinema.messaging.CinemaKybApprovedEvent;
import com.n4marco.omotickbsserver.cinema.messaging.CinemaKybRejectedEvent;
import com.n4marco.omotickbsserver.cinema.repository.CinemaRepository;
import com.n4marco.omotickbsserver.cinema.service.AdminCinemaService;
import com.n4marco.omotickbsserver.shared.entity.StatusActionLog;
import com.n4marco.omotickbsserver.shared.entity.VerificationStatus;
import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.exception.ErrorCode;
import com.n4marco.omotickbsserver.shared.repository.StatusActionLogRepository;
import com.n4marco.omotickbsserver.user.entity.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AdminCinemaServiceTest {

    @Mock private CinemaRepository cinemaRepository;
    @Mock private StatusActionLogRepository statusActionLogRepository;
    @Mock private ApplicationEventPublisher eventPublisher;
    @InjectMocks private AdminCinemaService adminCinemaService;

    private User buildUser(String email) {
        return User.builder()
                .id(UUID.randomUUID())
                .email(email)
                .fullName("Test User")
                .isActive(true)
                .build();
    }

    private Brand buildBrand(UUID id, String name, BrandStatus status, User owner) {
        return Brand.builder()
                .id(id)
                .name(name)
                .status(status)
                .owner(owner)
                .documents(new ArrayList<>())
                .build();
    }

    private Cinema buildCinema(UUID id, String name, CinemaStatus status, Brand brand, boolean isPrimary) {
        return Cinema.builder()
                .id(id)
                .name(name)
                .status(status)
                .brand(brand)
                .isPrimary(isPrimary)
                .documents(new ArrayList<>())
                .build();
    }

    @Nested
    @DisplayName("getKybQueue")
    class GetKybQueueTests {

        @Test
        @DisplayName("getKybQueue — sắp xếp mặc định theo submittedAt ASC khi sort trống")
        void getKybQueue_unsorted_shouldUseDefaultSort() {
            User owner = buildUser("owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.ACTIVE, owner);
            Cinema cinema = buildCinema(UUID.randomUUID(), "Cinema A", CinemaStatus.PENDING, brand, true);

            Pageable pageable = PageRequest.of(0, 10);
            Pageable expectedPageable = PageRequest.of(0, 10, Sort.by("submittedAt").ascending());

            Page<Cinema> pageResult = new PageImpl<>(List.of(cinema), expectedPageable, 1);
            when(cinemaRepository.findAllByStatusWithBrandExceptPrimary(CinemaStatus.PENDING, expectedPageable))
                    .thenReturn(pageResult);

            Page<CinemaReviewSummaryResponse> result = adminCinemaService.getKybQueue(CinemaStatus.PENDING, pageable);

            assertThat(result).isNotNull();
            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getContent().get(0).name()).isEqualTo("Cinema A");
            assertThat(((Object) result.getContent().get(0).brand()).toString()).contains("Brand A");
            verify(cinemaRepository).findAllByStatusWithBrandExceptPrimary(CinemaStatus.PENDING, expectedPageable);
        }

        @Test
        @DisplayName("getKybQueue — sắp xếp theo tham số truyền vào khi sort hợp lệ")
        void getKybQueue_sorted_shouldUseProvidedSort() {
            User owner = buildUser("owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.ACTIVE, owner);
            Cinema cinema = buildCinema(UUID.randomUUID(), "Cinema A", CinemaStatus.PENDING, brand, true);

            Pageable pageable = PageRequest.of(0, 10, Sort.by("name").descending());

            Page<Cinema> pageResult = new PageImpl<>(List.of(cinema), pageable, 1);
            when(cinemaRepository.findAllByStatusWithBrandExceptPrimary(CinemaStatus.PENDING, pageable))
                    .thenReturn(pageResult);

            Page<CinemaReviewSummaryResponse> result = adminCinemaService.getKybQueue(CinemaStatus.PENDING, pageable);

            assertThat(result).isNotNull();
            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getContent().get(0).name()).isEqualTo("Cinema A");
            verify(cinemaRepository).findAllByStatusWithBrandExceptPrimary(CinemaStatus.PENDING, pageable);
        }
    }

    @Nested
    @DisplayName("getKybDetail")
    class GetKybDetailTests {

        @Test
        @DisplayName("getKybDetail — tìm thấy rạp trả về thông tin chi tiết KYB thành công")
        void getKybDetail_exists_shouldReturnDetail() {
            UUID cinemaId = UUID.randomUUID();
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.ACTIVE, null);
            Cinema cinema = buildCinema(cinemaId, "Cinema A", CinemaStatus.PENDING, brand, true);

            when(cinemaRepository.findById(cinemaId)).thenReturn(Optional.of(cinema));

            CinemaReviewDetailResponse result = adminCinemaService.getKybDetail(cinemaId);

            assertThat(result).isNotNull();
            assertThat(result.id()).isEqualTo(cinemaId);
            assertThat(result.name()).isEqualTo("Cinema A");
            verify(cinemaRepository).findById(cinemaId);
        }

        @Test
        @DisplayName("getKybDetail — không tìm thấy rạp trả về null")
        void getKybDetail_notFound_shouldReturnNull() {
            UUID cinemaId = UUID.randomUUID();
            when(cinemaRepository.findById(cinemaId)).thenReturn(Optional.empty());

            CinemaReviewDetailResponse result = adminCinemaService.getKybDetail(cinemaId);

            assertThat(result).isNull();
            verify(cinemaRepository).findById(cinemaId);
        }
    }

    @Nested
    @DisplayName("approveKyb")
    class ApproveKybTests {

        @Test
        @DisplayName("approveKyb — rạp trạng thái PENDING duyệt thành công, chuyển status ACTIVE và bắn event")
        void approveKyb_pendingStatus_shouldApproveSuccessfully() {
            UUID cinemaId = UUID.randomUUID();
            User owner = buildUser("owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.ACTIVE, owner);
            Cinema cinema = buildCinema(cinemaId, "Cinema A", CinemaStatus.PENDING, brand, true);
            
            CinemaDocument doc = CinemaDocument.builder()
                    .id(UUID.randomUUID())
                    .cinema(cinema)
                    .documentNumber("DOC-12345")
                    .verificationStatus(VerificationStatus.PENDING)
                    .build();
            cinema.getDocuments().add(doc);

            User admin = buildUser("admin@example.com");
            admin.setFullName("Admin User");

            when(cinemaRepository.findByIdWithBrandAndDocuments(cinemaId)).thenReturn(Optional.of(cinema));
            when(cinemaRepository.save(any(Cinema.class))).thenAnswer(i -> i.getArgument(0));

            CinemaKybApproveResponse response = adminCinemaService.approveKyb(cinemaId, admin);

            assertThat(response).isNotNull();
            assertThat(response.cinemaId()).isEqualTo(cinemaId);
            assertThat(response.status()).isEqualTo(CinemaStatus.ACTIVE);

            verify(statusActionLogRepository).save(any(StatusActionLog.class));
            verify(eventPublisher).publishEvent(any(CinemaKybApprovedEvent.class));
            verify(cinemaRepository).save(argThat(c -> 
                    c.getStatus() == CinemaStatus.ACTIVE &&
                    "Admin User".equals(c.getVerifyBy()) &&
                    c.getVerifyAt() != null &&
                    c.getDocuments().stream().allMatch(d -> 
                            d.getVerificationStatus() == VerificationStatus.VERIFIED &&
                            admin.equals(d.getVerifiedBy()) &&
                            d.getVerifiedAt() != null
                    )
            ));
        }

        @Test
        @DisplayName("approveKyb — không tìm thấy rạp ném AppException NOT_FOUND")
        void approveKyb_cinemaNotFound_shouldThrowNotFoundException() {
            UUID cinemaId = UUID.randomUUID();
            User admin = buildUser("admin@example.com");

            when(cinemaRepository.findByIdWithBrandAndDocuments(cinemaId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> adminCinemaService.approveKyb(cinemaId, admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND));
        }

        @Test
        @DisplayName("approveKyb — rạp không ở trạng thái PENDING ném AppException INVALID_STATE")
        void approveKyb_notPendingStatus_shouldThrowInvalidStateException() {
            UUID cinemaId = UUID.randomUUID();
            User owner = buildUser("owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.ACTIVE, owner);
            Cinema cinema = buildCinema(cinemaId, "Cinema A", CinemaStatus.DRAFT, brand, true);
            User admin = buildUser("admin@example.com");

            when(cinemaRepository.findByIdWithBrandAndDocuments(cinemaId)).thenReturn(Optional.of(cinema));

            assertThatThrownBy(() -> adminCinemaService.approveKyb(cinemaId, admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.INVALID_STATE));
        }
    }

    @Nested
    @DisplayName("rejectKyb")
    class RejectKybTests {

        @Test
        @DisplayName("rejectKyb — rạp trạng thái PENDING từ chối thành công, chuyển status và tài liệu về DRAFT, bắn event")
        void rejectKyb_pendingStatus_shouldRejectSuccessfully() {
            UUID cinemaId = UUID.randomUUID();
            User owner = buildUser("owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.ACTIVE, owner);
            Cinema cinema = buildCinema(cinemaId, "Cinema A", CinemaStatus.PENDING, brand, true);
            
            CinemaDocument doc = CinemaDocument.builder()
                    .id(UUID.randomUUID())
                    .cinema(cinema)
                    .documentNumber("DOC-12345")
                    .verificationStatus(VerificationStatus.PENDING)
                    .build();
            cinema.getDocuments().add(doc);

            User admin = buildUser("admin@example.com");
            String reason = "Incorrect documents";

            when(cinemaRepository.findByIdWithBrandAndDocuments(cinemaId)).thenReturn(Optional.of(cinema));
            when(cinemaRepository.save(any(Cinema.class))).thenAnswer(i -> i.getArgument(0));

            CinemaKybRejectResponse response = adminCinemaService.rejectKyb(cinemaId, reason, admin);

            assertThat(response).isNotNull();
            assertThat(response.name()).isEqualTo("Cinema A");
            assertThat(response.message()).isEqualTo(reason);

            verify(statusActionLogRepository).save(any(StatusActionLog.class));
            verify(eventPublisher).publishEvent(any(CinemaKybRejectedEvent.class));
            verify(cinemaRepository).save(argThat(c -> 
                    c.getStatus() == CinemaStatus.DRAFT &&
                    reason.equals(c.getRejectionMessage()) &&
                    c.getDocuments().stream().allMatch(d -> 
                            d.getVerificationStatus() == VerificationStatus.DRAFT &&
                            reason.equals(d.getDocumentNote())
                    )
            ));
        }

        @Test
        @DisplayName("rejectKyb — lý do từ chối trống hoặc null ném AppException VALIDATION")
        void rejectKyb_blankReason_shouldThrowValidationException() {
            UUID cinemaId = UUID.randomUUID();
            User admin = buildUser("admin@example.com");

            assertThatThrownBy(() -> adminCinemaService.rejectKyb(cinemaId, null, admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.VALIDATION));

            assertThatThrownBy(() -> adminCinemaService.rejectKyb(cinemaId, "   ", admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.VALIDATION));
        }

        @Test
        @DisplayName("rejectKyb — không tìm thấy rạp ném AppException NOT_FOUND")
        void rejectKyb_cinemaNotFound_shouldThrowNotFoundException() {
            UUID cinemaId = UUID.randomUUID();
            User admin = buildUser("admin@example.com");
            String reason = "Reason";

            when(cinemaRepository.findByIdWithBrandAndDocuments(cinemaId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> adminCinemaService.rejectKyb(cinemaId, reason, admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND));
        }

        @Test
        @DisplayName("rejectKyb — rạp không ở trạng thái PENDING ném AppException INVALID_STATE")
        void rejectKyb_notPendingStatus_shouldThrowInvalidStateException() {
            UUID cinemaId = UUID.randomUUID();
            User owner = buildUser("owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.ACTIVE, owner);
            Cinema cinema = buildCinema(cinemaId, "Cinema A", CinemaStatus.DRAFT, brand, true);
            User admin = buildUser("admin@example.com");
            String reason = "Reason";

            when(cinemaRepository.findByIdWithBrandAndDocuments(cinemaId)).thenReturn(Optional.of(cinema));

            assertThatThrownBy(() -> adminCinemaService.rejectKyb(cinemaId, reason, admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.INVALID_STATE));
        }
    }
}
