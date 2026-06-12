package com.n4marco.omotickbsserver.unitTests.brand;

import com.n4marco.omotickbsserver.brand.dto.*;
import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandDocument;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;
import com.n4marco.omotickbsserver.brand.messaging.BrandApprovedEvent;
import com.n4marco.omotickbsserver.brand.messaging.BrandRejectedEvent;
import com.n4marco.omotickbsserver.brand.repository.BrandDocumentRepository;
import com.n4marco.omotickbsserver.brand.repository.BrandRepository;
import com.n4marco.omotickbsserver.brand.service.AdminBrandService;
import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocument;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;
import com.n4marco.omotickbsserver.cinema.repository.CinemaDocumentRepository;
import com.n4marco.omotickbsserver.cinema.repository.CinemaRepository;
import com.n4marco.omotickbsserver.shared.entity.LogEntityType;
import com.n4marco.omotickbsserver.shared.entity.StatusActionLog;
import com.n4marco.omotickbsserver.shared.entity.VerificationStatus;
import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.exception.ErrorCode;
import com.n4marco.omotickbsserver.shared.repository.StatusActionLogRepository;
import com.n4marco.omotickbsserver.user.entity.Role;
import com.n4marco.omotickbsserver.user.entity.User;
import com.n4marco.omotickbsserver.user.entity.UserRoleScope;
import com.n4marco.omotickbsserver.user.repository.RoleRepository;
import com.n4marco.omotickbsserver.user.repository.UserRoleScopeRepository;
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
import java.util.stream.StreamSupport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminBrandServiceTest {

    @Mock private BrandRepository brandRepository;
    @Mock private BrandDocumentRepository brandDocumentRepository;
    @Mock private CinemaRepository cinemaRepository;
    @Mock private CinemaDocumentRepository cinemaDocumentRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private UserRoleScopeRepository userRoleScopeRepository;
    @Mock private StatusActionLogRepository statusActionLogRepository;
    @Mock private ApplicationEventPublisher eventPublisher;
    @InjectMocks private AdminBrandService adminBrandService;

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
    @DisplayName("getReviewQueue")
    class GetReviewQueueTests {

        @Test
        @DisplayName("sắp xếp mặc định theo createdAt ASC khi sort trống")
        void getReviewQueue_unsorted_shouldUseDefaultSort() {
            User owner = buildUser("owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.PENDING, owner);
            Cinema cinema = buildCinema(UUID.randomUUID(), "Cinema A", CinemaStatus.PENDING, brand, true);

            Pageable pageable = PageRequest.of(0, 10);
            Pageable expectedPageable = PageRequest.of(0, 10, Sort.by("createdAt").ascending());

            Page<Object[]> pageResult = new PageImpl<>(List.of(new Object[][]{ {brand, cinema} }), expectedPageable, 1);
            when(brandRepository.findAllByStatusWithOwnerAndPrimaryCinema(BrandStatus.PENDING, expectedPageable))
                    .thenReturn(pageResult);

            Page<BrandReviewSummaryResponse> result = adminBrandService.getReviewQueue(BrandStatus.PENDING, pageable);

            assertThat(result).isNotNull();
            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getContent().get(0).name()).isEqualTo("Brand A");
            verify(brandRepository).findAllByStatusWithOwnerAndPrimaryCinema(BrandStatus.PENDING, expectedPageable);
        }

        @Test
        @DisplayName("sắp xếp theo tham số truyền vào khi sort hợp lệ")
        void getReviewQueue_sorted_shouldUseProvidedSort() {
            User owner = buildUser("owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.PENDING, owner);
            Cinema cinema = buildCinema(UUID.randomUUID(), "Cinema A", CinemaStatus.PENDING, brand, true);

            Pageable pageable = PageRequest.of(0, 10, Sort.by("name").descending());

            Page<Object[]> pageResult = new PageImpl<>(List.of(new Object[][]{ {brand, cinema} }), pageable, 1);
            when(brandRepository.findAllByStatusWithOwnerAndPrimaryCinema(BrandStatus.PENDING, pageable))
                    .thenReturn(pageResult);

            Page<BrandReviewSummaryResponse> result = adminBrandService.getReviewQueue(BrandStatus.PENDING, pageable);

            assertThat(result).isNotNull();
            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getContent().get(0).name()).isEqualTo("Brand A");
            verify(brandRepository).findAllByStatusWithOwnerAndPrimaryCinema(BrandStatus.PENDING, pageable);
        }
    }

    @Nested
    @DisplayName("getBrandReviewDetail")
    class GetBrandReviewDetailTests {

        @Test
        @DisplayName("tìm thấy brand và primary cinema trả về đầy đủ chi tiết")
        void getBrandReviewDetail_exists_shouldReturnDetail() {
            UUID brandId = UUID.randomUUID();
            User owner = buildUser("owner@example.com");
            Brand brand = buildBrand(brandId, "Brand A", BrandStatus.PENDING, owner);
            Cinema cinema = buildCinema(UUID.randomUUID(), "Cinema A", CinemaStatus.PENDING, brand, true);

            when(brandRepository.findByIdWithOwner(brandId)).thenReturn(Optional.of(brand));
            when(cinemaRepository.findByBrand_IdAndIsPrimaryTrue(brandId)).thenReturn(Optional.of(cinema));

            BrandReviewDetailResponse result = adminBrandService.getBrandReviewDetail(brandId);

            assertThat(result).isNotNull();
            assertThat(result.name()).isEqualTo("Brand A");
            assertThat(result.primaryCinema()).isNotNull();
            assertThat(((Object) result.primaryCinema()).toString()).contains("Cinema A");
        }

        @Test
        @DisplayName("không tìm thấy primary cinema ném AppException INVALID_STATE")
        void getBrandReviewDetail_noPrimaryCinema_shouldThrowInvalidStateException() {
            UUID brandId = UUID.randomUUID();
            User owner = buildUser("owner@example.com");
            Brand brand = buildBrand(brandId, "Brand A", BrandStatus.PENDING, owner);

            when(brandRepository.findByIdWithOwner(brandId)).thenReturn(Optional.of(brand));
            when(cinemaRepository.findByBrand_IdAndIsPrimaryTrue(brandId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> adminBrandService.getBrandReviewDetail(brandId))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.INVALID_STATE));
        }

        @Test
        @DisplayName("không tìm thấy brand ném AppException NOT_FOUND")
        void getBrandReviewDetail_notFound_shouldThrowNotFoundException() {
            UUID brandId = UUID.randomUUID();
            when(brandRepository.findByIdWithOwner(brandId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> adminBrandService.getBrandReviewDetail(brandId))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND));
        }
    }

    @Nested
    @DisplayName("approveBrand")
    class ApproveBrandTests {

        @Test
        @DisplayName("brand trạng thái PENDING duyệt thành công, chuyển status ACTIVE và bắn event")
        void approveBrand_pendingStatus_shouldApproveSuccessfully() {
            // --- Arrange ---
            UUID brandId = UUID.randomUUID();
            User owner = buildUser("owner@example.com");
            Brand brand = buildBrand(brandId, "Brand A", BrandStatus.PENDING, owner);

            BrandDocument brandDoc = BrandDocument.builder()
                    .id(UUID.randomUUID())
                    .brand(brand)
                    .verificationStatus(VerificationStatus.PENDING)
                    .build();
            brand.getDocuments().add(brandDoc);

            Cinema primaryCinema = buildCinema(UUID.randomUUID(), "Cinema A", CinemaStatus.PENDING, brand, true);
            CinemaDocument cinemaDoc = CinemaDocument.builder()
                    .id(UUID.randomUUID())
                    .cinema(primaryCinema)
                    .documentNumber("123456")
                    .verificationStatus(VerificationStatus.PENDING)
                    .build();

            User admin = buildUser("admin@example.com");
            Role brandAdminRole = new Role();
            brandAdminRole.setRoleName("BRAND_ADMIN");

            Role cinemaManagerRole = new Role();
            cinemaManagerRole.setRoleName("CINEMA_MANAGER");

            when(brandRepository.findByIdWithOwner(brandId)).thenReturn(Optional.of(brand));
            when(cinemaRepository.findByBrand_IdAndIsPrimaryTrue(brandId)).thenReturn(Optional.of(primaryCinema));
            when(cinemaDocumentRepository.findAllByCinema_IdAndDocumentNumberIsNotNull(primaryCinema.getId()))
                    .thenReturn(List.of(cinemaDoc));
            when(roleRepository.findByRoleName("BRAND_ADMIN")).thenReturn(brandAdminRole);
            when(roleRepository.findByRoleName("CINEMA_MANAGER")).thenReturn(cinemaManagerRole);
            // --- Act ---
            BrandKybApproveResponse result = adminBrandService.approveBrand(brandId, admin);

            // --- Assert: return value ---
            assertThat(result).isNotNull();
            assertThat(result.status()).isEqualTo(BrandStatus.ACTIVE);
            assertThat(result.name()).isEqualTo("Brand A");

            // --- Assert: Brand state ---
            assertThat(brand.getStatus()).isEqualTo(BrandStatus.ACTIVE);
            assertThat(brand.getActivatedBy()).isEqualTo(admin);
            assertThat(brand.getActivatedAt()).isNotNull();

            // --- Assert: BrandDocument state ---
            assertThat(brandDoc.getVerificationStatus()).isEqualTo(VerificationStatus.VERIFIED);
            assertThat(brandDoc.getVerifiedBy()).isEqualTo(admin);
            assertThat(brandDoc.getVerifiedAt()).isNotNull();

            // --- Assert: Cinema state ---
            assertThat(primaryCinema.getStatus()).isEqualTo(CinemaStatus.ACTIVE);

            // --- Assert: CinemaDocument state ---
            assertThat(cinemaDoc.getVerificationStatus()).isEqualTo(VerificationStatus.VERIFIED);
            assertThat(cinemaDoc.getVerifiedBy()).isEqualTo(admin);
            assertThat(cinemaDoc.getVerifiedAt()).isNotNull();

            // --- Verify: UserRoleScope được tạo đúng ---
            verify(userRoleScopeRepository).save(argThat(scope ->
                    owner.equals(scope.getUser()) &&
                            brandAdminRole.equals(scope.getRole()) &&
                            brand.equals(scope.getBrand()) &&
                            scope.getCinema() == null
            ));
            verify(userRoleScopeRepository).save(argThat(scope ->
                    owner.equals(scope.getUser()) &&
                            cinemaManagerRole.equals(scope.getRole()) &&
                            brand.equals(scope.getBrand()) &&
                            primaryCinema.equals(scope.getCinema())
            ));

            // --- Verify: StatusActionLog đúng nội dung ---
            verify(statusActionLogRepository).save(argThat(log ->
                    LogEntityType.CINEMA.equals(log.getEntityType()) &&
                            primaryCinema.getId().equals(log.getEntityId()) &&
                            CinemaStatus.PENDING.name().equals(log.getPreviousStatus()) &&
                            CinemaStatus.ACTIVE.name().equals(log.getNextStatus()) &&
                            admin.equals(log.getActionBy())
            ));
            verify(statusActionLogRepository).save(argThat(log ->
                    LogEntityType.BRAND.equals(log.getEntityType()) &&
                            brandId.equals(log.getEntityId()) &&
                            BrandStatus.PENDING.name().equals(log.getPreviousStatus()) &&
                            BrandStatus.ACTIVE.name().equals(log.getNextStatus()) &&
                            admin.equals(log.getActionBy())
            ));

            // --- Verify: Event bắn đúng brandId và email ---
            verify(eventPublisher).publishEvent(argThat((BrandApprovedEvent event) -> {
                return brandId.equals(event.brandId())
                        && owner.getEmail().equals(event.ownerEmail());
            }));
        }

        @Test
        @DisplayName("không tìm thấy brand ném AppException NOT_FOUND")
        void approveBrand_brandNotFound_shouldThrowNotFoundException() {
            UUID brandId = UUID.randomUUID();
            User admin = buildUser("admin@example.com");
            when(brandRepository.findByIdWithOwner(brandId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> adminBrandService.approveBrand(brandId, admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND));
        }

        @Test
        @DisplayName("brand không ở trạng thái PENDING ném AppException INVALID_STATE")
        void approveBrand_notPendingStatus_shouldThrowInvalidStateException() {
            UUID brandId = UUID.randomUUID();
            User owner = buildUser("owner@example.com");
            Brand brand = buildBrand(brandId, "Brand A", BrandStatus.ACTIVE, owner);
            User admin = buildUser("admin@example.com");

            when(brandRepository.findByIdWithOwner(brandId)).thenReturn(Optional.of(brand));

            assertThatThrownBy(() -> adminBrandService.approveBrand(brandId, admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.INVALID_STATE));
        }

        @Test
        @DisplayName("không tìm thấy primary cinema ném AppException INVALID_STATE")
        void approveBrand_primaryCinemaNotFound_shouldThrowInvalidStateException() {
            UUID brandId = UUID.randomUUID();
            User owner = buildUser("owner@example.com");
            Brand brand = buildBrand(brandId, "Brand A", BrandStatus.PENDING, owner);
            User admin = buildUser("admin@example.com");

            when(brandRepository.findByIdWithOwner(brandId)).thenReturn(Optional.of(brand));
            when(cinemaRepository.findByBrand_IdAndIsPrimaryTrue(brandId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> adminBrandService.approveBrand(brandId, admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.INVALID_STATE));
        }

        @Test
        @DisplayName("primary cinema không ở trạng thái PENDING ném AppException INVALID_STATE")
        void approveBrand_primaryCinemaNotPending_shouldThrowInvalidStateException() {
            UUID brandId = UUID.randomUUID();
            User owner = buildUser("owner@example.com");
            Brand brand = buildBrand(brandId, "Brand A", BrandStatus.PENDING, owner);
            Cinema primaryCinema = buildCinema(UUID.randomUUID(), "Cinema A", CinemaStatus.ACTIVE, brand, true);
            User admin = buildUser("admin@example.com");

            when(brandRepository.findByIdWithOwner(brandId)).thenReturn(Optional.of(brand));
            when(cinemaRepository.findByBrand_IdAndIsPrimaryTrue(brandId)).thenReturn(Optional.of(primaryCinema));

            assertThatThrownBy(() -> adminBrandService.approveBrand(brandId, admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.INVALID_STATE));
        }
    }

    @Nested
    @DisplayName("rejectBrand")
    class RejectBrandTests {

        @Test
        @DisplayName("brand trạng thái PENDING từ chối thành công, chuyển status và tài liệu về DRAFT, bắn event")
        void rejectBrand_pendingStatus_shouldRejectSuccessfully() {
            UUID brandId = UUID.randomUUID();
            User owner = buildUser("owner@example.com");
            Brand brand = buildBrand(brandId, "Brand A", BrandStatus.PENDING, owner);
            BrandDocument doc = BrandDocument.builder()
                    .id(UUID.randomUUID())
                    .brand(brand)
                    .verificationStatus(VerificationStatus.PENDING)
                    .build();
            brand.getDocuments().add(doc);

            Cinema primaryCinema = buildCinema(UUID.randomUUID(), "Cinema A", CinemaStatus.PENDING, brand, true);
            CinemaDocument cinemaDoc = CinemaDocument.builder()
                    .id(UUID.randomUUID())
                    .cinema(primaryCinema)
                    .verificationStatus(VerificationStatus.PENDING)
                    .build();
            primaryCinema.getDocuments().add(cinemaDoc);

            User admin = buildUser("admin@example.com");
            String reason = "Incorrect documents";

            when(brandRepository.findByIdWithOwner(brandId)).thenReturn(Optional.of(brand));
            when(brandRepository.save(any(Brand.class))).thenAnswer(i -> i.getArgument(0));
            when(cinemaRepository.findByBrand_IdAndIsPrimaryTrue(brandId)).thenReturn(Optional.of(primaryCinema));
            when(cinemaDocumentRepository.findAllByCinema_Id(primaryCinema.getId())).thenReturn(List.of(cinemaDoc));
            when(cinemaRepository.save(any(Cinema.class))).thenAnswer(i -> i.getArgument(0));

            BrandKybRejectResponse result = adminBrandService.rejectBrand(brandId, reason, admin);

            assertThat(result).isNotNull();
            assertThat(result.name()).isEqualTo("Brand A");
            assertThat(result.message()).isEqualTo(reason);

            verify(brandRepository).save(argThat(b -> 
                    b.getStatus() == BrandStatus.DRAFT &&
                    reason.equals(b.getRejectionMessage())
            ));
            verify(brandDocumentRepository).saveAll(argThat(docs -> 
                    StreamSupport.stream(docs.spliterator(), false)
                            .allMatch(d -> d.getVerificationStatus() == VerificationStatus.DRAFT)
            ));
            verify(cinemaRepository).save(argThat(c -> 
                    c.getStatus() == CinemaStatus.DRAFT &&
                    reason.equals(c.getRejectionMessage())
            ));
            verify(cinemaDocumentRepository).saveAll(argThat(docs -> 
                    StreamSupport.stream(docs.spliterator(), false)
                            .allMatch(d -> d.getVerificationStatus() == VerificationStatus.DRAFT)
            ));
            verify(statusActionLogRepository, times(2)).save(any(StatusActionLog.class));
            verify(eventPublisher).publishEvent(any(BrandRejectedEvent.class));
        }

        @Test
        @DisplayName("không tìm thấy brand ném AppException NOT_FOUND")
        void rejectBrand_brandNotFound_shouldThrowNotFoundException() {
            UUID brandId = UUID.randomUUID();
            User admin = buildUser("admin@example.com");
            when(brandRepository.findByIdWithOwner(brandId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> adminBrandService.rejectBrand(brandId, "reason", admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND));
        }

        @Test
        @DisplayName("brand không ở trạng thái PENDING ném AppException INVALID_STATE")
        void rejectBrand_notPendingStatus_shouldThrowInvalidStateException() {
            UUID brandId = UUID.randomUUID();
            User owner = buildUser("owner@example.com");
            Brand brand = buildBrand(brandId, "Brand A", BrandStatus.DRAFT, owner);
            User admin = buildUser("admin@example.com");

            when(brandRepository.findByIdWithOwner(brandId)).thenReturn(Optional.of(brand));

            assertThatThrownBy(() -> adminBrandService.rejectBrand(brandId, "reason", admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.INVALID_STATE));
        }

        @Test
        @DisplayName("không tìm thấy primary cinema ném AppException INVALID_STATE")
        void rejectBrand_primaryCinemaNotFound_shouldThrowInvalidStateException() {
            UUID brandId = UUID.randomUUID();
            User owner = buildUser("owner@example.com");
            Brand brand = buildBrand(brandId, "Brand A", BrandStatus.PENDING, owner);
            User admin = buildUser("admin@example.com");

            when(brandRepository.findByIdWithOwner(brandId)).thenReturn(Optional.of(brand));
            when(cinemaRepository.findByBrand_IdAndIsPrimaryTrue(brandId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> adminBrandService.rejectBrand(brandId, "reason", admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.INVALID_STATE));
        }
    }
}
