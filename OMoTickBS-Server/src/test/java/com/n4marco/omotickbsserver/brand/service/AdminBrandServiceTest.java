package com.n4marco.omotickbsserver.brand.service;

import com.n4marco.omotickbsserver.brand.dto.BrandApproveResponse;
import com.n4marco.omotickbsserver.brand.dto.BrandRejectResponse;
import com.n4marco.omotickbsserver.brand.dto.BrandReviewDetailResponse;
import com.n4marco.omotickbsserver.brand.dto.BrandReviewSummaryResponse;
import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandDocument;
import com.n4marco.omotickbsserver.brand.entity.BrandDocumentType;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;
import com.n4marco.omotickbsserver.brand.messaging.BrandApprovedEvent;
import com.n4marco.omotickbsserver.brand.messaging.BrandRejectedEvent;
import com.n4marco.omotickbsserver.brand.repository.BrandDocumentRepository;
import com.n4marco.omotickbsserver.brand.repository.BrandRepository;
import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocument;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocumentType;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;
import com.n4marco.omotickbsserver.cinema.repository.CinemaDocumentRepository;
import com.n4marco.omotickbsserver.cinema.repository.CinemaRepository;
import com.n4marco.omotickbsserver.shared.entity.MediaType;
import com.n4marco.omotickbsserver.shared.entity.StatusActionLog;
import com.n4marco.omotickbsserver.shared.entity.VerificationMedia;
import com.n4marco.omotickbsserver.shared.entity.VerificationStatus;
import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.repository.StatusActionLogRepository;
import com.n4marco.omotickbsserver.shared.repository.VerificationMediaRepository;
import com.n4marco.omotickbsserver.user.entity.Role;
import com.n4marco.omotickbsserver.user.entity.User;
import com.n4marco.omotickbsserver.user.entity.UserRoleScope;
import com.n4marco.omotickbsserver.user.repository.RoleRepository;
import com.n4marco.omotickbsserver.user.repository.UserRoleScopeRepository;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.*;

/**
 * Unit tests cho AdminBrandService — getReviewQueue, getBrandReviewDetail.
 * Mockito thuần; không cần Spring context hay DB thật.
 */
@ExtendWith(MockitoExtension.class)
class AdminBrandServiceTest {

    @Mock private BrandRepository brandRepository;
    @Mock private BrandDocumentRepository brandDocumentRepository;
    @Mock private CinemaRepository cinemaRepository;
    @Mock private CinemaDocumentRepository cinemaDocumentRepository;
    @Mock private VerificationMediaRepository verificationMediaRepository;
    @Mock private StatusActionLogRepository statusActionLogRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private UserRoleScopeRepository userRoleScopeRepository;
    @Mock private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private AdminBrandService adminBrandService;

    // ─── Fixtures ─────────────────────────────────────────────────────────────

    private static final UUID BRAND_ID  = UUID.randomUUID();
    private static final UUID CINEMA_ID = UUID.randomUUID();
    private static final UUID OWNER_ID  = UUID.randomUUID();
    /** Actor là SUPER_ADMIN thực hiện thao tác duyệt — khác với owner của brand. */
    private static final UUID ADMIN_ID  = UUID.randomUUID();

    private User owner;
    private User admin;
    private Brand pendingBrand;

    @BeforeEach
    void setUp() {
        owner = User.builder()
                .userId(OWNER_ID)
                .email("partner@test.com")
                .fullName("Nguyễn Đối Tác")
                .passwordHash("hashed")
                .isActive(true)
                .build();
        owner.setRoleScopes(List.of());

        admin = User.builder()
                .userId(ADMIN_ID)
                .email("admin@system.com")
                .fullName("Super Admin")
                .passwordHash("hashed_admin")
                .isActive(true)
                .build();
        admin.setRoleScopes(List.of());

        pendingBrand = Brand.builder()
                .brandId(BRAND_ID)
                .name("CGV Việt Nam")
                .logoUrl("https://cdn/logo.png")
                .description("Chuỗi rạp lớn nhất")
                .owner(owner)
                .status(BrandStatus.PENDING)
                .build();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // getReviewQueue
    // ─────────────────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("getReviewQueue")
    class GetReviewQueueTests {

        @Test
        @DisplayName("có brands PENDING → trả về Page chứa summary response đúng owner info")
        void getReviewQueue_withPendingBrands_returnsMappedPage() {
            // Arrange
            Pageable pageable = PageRequest.of(0, 20);
            Page<Brand> brandPage = new PageImpl<>(List.of(pendingBrand), pageable, 1);
            // Service thay thế unsorted pageable bằng sorted → dùng any(Pageable.class)
            when(brandRepository.findAllByStatusWithOwner(eq(BrandStatus.PENDING), any(Pageable.class))).thenReturn(brandPage);

            // Act
            Page<BrandReviewSummaryResponse> result = adminBrandService.getReviewQueue(BrandStatus.PENDING, pageable);

            // Assert
            assertThat(result.getTotalElements()).isEqualTo(1);

            BrandReviewSummaryResponse summary = result.getContent().get(0);
            assertThat(summary.brandId()).isEqualTo(BRAND_ID);
            assertThat(summary.name()).isEqualTo("CGV Việt Nam");
            assertThat(summary.logoUrl()).isEqualTo("https://cdn/logo.png");
            assertThat(summary.status()).isEqualTo(BrandStatus.PENDING);
            assertThat(summary.ownerEmail()).isEqualTo("partner@test.com");
            assertThat(summary.ownerFullName()).isEqualTo("Nguyễn Đối Tác");
        }

        @Test
        @DisplayName("không có brand nào → trả về Page rỗng")
        void getReviewQueue_noBrands_returnsEmptyPage() {
            Pageable pageable = PageRequest.of(0, 20);
            when(brandRepository.findAllByStatusWithOwner(eq(BrandStatus.PENDING), any(Pageable.class)))
                    .thenReturn(Page.empty());

            Page<BrandReviewSummaryResponse> result = adminBrandService.getReviewQueue(BrandStatus.PENDING, pageable);

            assertThat(result.isEmpty()).isTrue();
            assertThat(result.getTotalElements()).isZero();
        }

        @Test
        @DisplayName("có thể lọc theo status khác (DRAFT)")
        void getReviewQueue_draftStatus_passesCorrectStatusToRepository() {
            Pageable pageable = PageRequest.of(0, 20);
            when(brandRepository.findAllByStatusWithOwner(eq(BrandStatus.DRAFT), any(Pageable.class)))
                    .thenReturn(Page.empty());

            adminBrandService.getReviewQueue(BrandStatus.DRAFT, pageable);

            verify(brandRepository).findAllByStatusWithOwner(eq(BrandStatus.DRAFT), any(Pageable.class));
            verify(brandRepository, never()).findAllByStatusWithOwner(eq(BrandStatus.PENDING), any(Pageable.class));
        }

        @Test
        @DisplayName("pageable không có sort → service áp dụng createdAt ASC mặc định")
        void getReviewQueue_unsortedPageable_appliesCreatedAtAscSort() {
            Pageable unsorted = PageRequest.of(0, 20); // Sort.unsorted()
            when(brandRepository.findAllByStatusWithOwner(eq(BrandStatus.PENDING), any(Pageable.class)))
                    .thenReturn(Page.empty());

            adminBrandService.getReviewQueue(BrandStatus.PENDING, unsorted);

            // Verify repo được gọi với pageable có sort createdAt ASC
            Pageable expected = PageRequest.of(0, 20, Sort.by("createdAt").ascending());
            verify(brandRepository).findAllByStatusWithOwner(BrandStatus.PENDING, expected);
        }

        @Test
        @DisplayName("pageable đã có sort → service giữ nguyên sort của caller")
        void getReviewQueue_sortedPageable_preservesCallerSort() {
            Sort callerSort = Sort.by("name").descending();
            Pageable sorted = PageRequest.of(0, 10, callerSort);
            when(brandRepository.findAllByStatusWithOwner(eq(BrandStatus.PENDING), any(Pageable.class)))
                    .thenReturn(Page.empty());

            adminBrandService.getReviewQueue(BrandStatus.PENDING, sorted);

            // Repo phải được gọi với đúng pageable của caller, không bị override
            verify(brandRepository).findAllByStatusWithOwner(BrandStatus.PENDING, sorted);
        }

        @Test
        @DisplayName("brand không có owner (null) → ownerEmail và ownerFullName trả về null thay vì NPE")
        void getReviewQueue_brandWithoutOwner_returnsNullOwnerFields() {
            Brand brandNoOwner = Brand.builder()
                    .brandId(UUID.randomUUID())
                    .name("Orphan Brand")
                    .owner(null)
                    .status(BrandStatus.PENDING)
                    .build();

            Pageable pageable = PageRequest.of(0, 20);
            when(brandRepository.findAllByStatusWithOwner(eq(BrandStatus.PENDING), any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(brandNoOwner)));

            Page<BrandReviewSummaryResponse> result = adminBrandService.getReviewQueue(BrandStatus.PENDING, pageable);

            BrandReviewSummaryResponse summary = result.getContent().get(0);
            assertThat(summary.ownerEmail()).isNull();
            assertThat(summary.ownerFullName()).isNull();
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // getBrandReviewDetail
    // ─────────────────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("getBrandReviewDetail")
    class GetBrandReviewDetailTests {

        private Cinema primaryCinema;
        private BrandDocument brandDoc;
        private CinemaDocument cinemaDoc;

        @BeforeEach
        void setUpEntities() {
            primaryCinema = Cinema.builder()
                    .cinemaId(CINEMA_ID)
                    .brand(pendingBrand)
                    .name("CGV Vincom")
                    .address("191 Bà Triệu, Hai Bà Trưng, Hà Nội")
                    .provinceName("Hà Nội")
                    .lat(new BigDecimal("21.01245678"))
                    .longitude(new BigDecimal("105.84612345"))
                    .status(CinemaStatus.PENDING)
                    .isPrimary(true)
                    .build();

            brandDoc = BrandDocument.builder()
                    .id(UUID.randomUUID())
                    .brand(pendingBrand)
                    .documentType(BrandDocumentType.BUSINESS_REGISTRATION_CERTIFICATE)
                    .documentNote("Bản sao có công chứng")
                    .verificationStatus(VerificationStatus.PENDING)
                    .build();

            cinemaDoc = CinemaDocument.builder()
                    .id(UUID.randomUUID())
                    .cinema(primaryCinema)
                    .documentType(CinemaDocumentType.FIRE_SAFETY_CERTIFICATE)
                    .documentNote(null)
                    .verificationStatus(VerificationStatus.PENDING)
                    .build();

            // Brand entity mang sẵn documents
            pendingBrand.setDocuments(new ArrayList<>(List.of(brandDoc)));
        }

        @Test
        @DisplayName("happy path: trả về đầy đủ brand info, brand docs, primary cinema, cinema docs")
        void getBrandReviewDetail_fullData_returnsCompleteResponse() {
            // Arrange
            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));
            when(cinemaRepository.findByBrand_BrandIdAndIsPrimaryTrue(BRAND_ID)).thenReturn(Optional.of(primaryCinema));
            when(cinemaDocumentRepository.findAllByCinema_CinemaId(CINEMA_ID)).thenReturn(List.of(cinemaDoc));

            VerificationMedia brandMedia = VerificationMedia.builder()
                    .id(UUID.randomUUID())
                    .brandDocument(brandDoc)
                    .fileUrl("https://cdn/gcndkdn.pdf")
                    .fileType(MediaType.PDF)
                    .build();
            VerificationMedia cinemaMedia = VerificationMedia.builder()
                    .id(UUID.randomUUID())
                    .cinemaDocument(cinemaDoc)
                    .fileUrl("https://cdn/pccc.jpg")
                    .fileType(MediaType.IMAGE)
                    .build();

            when(verificationMediaRepository.findAllByBrandDocument_IdIn(anyCollection())).thenReturn(List.of(brandMedia));
            when(verificationMediaRepository.findAllByCinemaDocument_IdIn(anyCollection())).thenReturn(List.of(cinemaMedia));

            // Act
            BrandReviewDetailResponse detail = adminBrandService.getBrandReviewDetail(BRAND_ID);

            // Assert — brand
            assertThat(detail.brandId()).isEqualTo(BRAND_ID);
            assertThat(detail.name()).isEqualTo("CGV Việt Nam");
            assertThat(detail.description()).isEqualTo("Chuỗi rạp lớn nhất");
            assertThat(detail.status()).isEqualTo(BrandStatus.PENDING);
            assertThat(detail.ownerEmail()).isEqualTo("partner@test.com");

            // Assert — brand documents
            assertThat(detail.brandDocuments()).hasSize(1);
            assertThat(detail.brandDocuments().get(0).documentType())
                    .isEqualTo(BrandDocumentType.BUSINESS_REGISTRATION_CERTIFICATE);
            assertThat(detail.brandDocuments().get(0).documentNote()).isEqualTo("Bản sao có công chứng");
            assertThat(detail.brandDocuments().get(0).fileUrls()).containsExactly("https://cdn/gcndkdn.pdf");

            // Assert — cinema
            assertThat(detail.primaryCinema()).isNotNull();
            assertThat(detail.primaryCinema().cinemaId()).isEqualTo(CINEMA_ID);
            assertThat(detail.primaryCinema().name()).isEqualTo("CGV Vincom");

            // Assert — cinema documents
            assertThat(detail.cinemaDocuments()).hasSize(1);
            assertThat(detail.cinemaDocuments().get(0).documentType())
                    .isEqualTo(CinemaDocumentType.FIRE_SAFETY_CERTIFICATE);
            assertThat(detail.cinemaDocuments().get(0).fileUrls()).containsExactly("https://cdn/pccc.jpg");
        }

        @Test
        @DisplayName("brand không tồn tại → ném ERR_BRAND_NOT_FOUND (404 NOT FOUND)")
        void getBrandReviewDetail_brandNotFound_throwsNotFound() {
            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> adminBrandService.getBrandReviewDetail(BRAND_ID))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        AppException appEx = (AppException) ex;
                        assertThat(appEx.getCode()).isEqualTo("ERR_BRAND_NOT_FOUND");
                        assertThat(appEx.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    });

            // Không tra cứu cinema khi brand không tìm thấy
            verifyNoInteractions(cinemaRepository, cinemaDocumentRepository, verificationMediaRepository);
        }

        @Test
        @DisplayName("brand chưa có rạp chính → primaryCinema null, cinemaDocuments rỗng")
        void getBrandReviewDetail_noPrimaryCinema_returnsNullCinema() {
            pendingBrand.setDocuments(new ArrayList<>());
            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));
            when(cinemaRepository.findByBrand_BrandIdAndIsPrimaryTrue(BRAND_ID)).thenReturn(Optional.empty());

            BrandReviewDetailResponse detail = adminBrandService.getBrandReviewDetail(BRAND_ID);

            assertThat(detail.primaryCinema()).isNull();
            assertThat(detail.cinemaDocuments()).isEmpty();
            verifyNoInteractions(cinemaDocumentRepository);
        }

        @Test
        @DisplayName("brand không có giấy tờ → brandDocuments rỗng, không gọi VerificationMediaRepository")
        void getBrandReviewDetail_noBrandDocuments_returnsEmptyDocs() {
            pendingBrand.setDocuments(new ArrayList<>());
            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));
            when(cinemaRepository.findByBrand_BrandIdAndIsPrimaryTrue(BRAND_ID)).thenReturn(Optional.empty());

            BrandReviewDetailResponse detail = adminBrandService.getBrandReviewDetail(BRAND_ID);

            assertThat(detail.brandDocuments()).isEmpty();
            verify(verificationMediaRepository, never()).findAllByBrandDocument_IdIn(anyCollection());
        }

        @Test
        @DisplayName("document có nhiều file → fileUrls chứa đúng danh sách URL tương ứng")
        void getBrandReviewDetail_documentWithMultipleFiles_allUrlsGroupedCorrectly() {
            UUID docId = brandDoc.getId();

            VerificationMedia media1 = VerificationMedia.builder()
                    .id(UUID.randomUUID())
                    .brandDocument(brandDoc)
                    .fileUrl("https://cdn/mat-truoc.jpg")
                    .fileType(MediaType.IMAGE)
                    .build();
            VerificationMedia media2 = VerificationMedia.builder()
                    .id(UUID.randomUUID())
                    .brandDocument(brandDoc)
                    .fileUrl("https://cdn/mat-sau.jpg")
                    .fileType(MediaType.IMAGE)
                    .build();

            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));
            when(cinemaRepository.findByBrand_BrandIdAndIsPrimaryTrue(BRAND_ID)).thenReturn(Optional.empty());
            when(verificationMediaRepository.findAllByBrandDocument_IdIn(List.of(docId)))
                    .thenReturn(List.of(media1, media2));

            BrandReviewDetailResponse detail = adminBrandService.getBrandReviewDetail(BRAND_ID);

            assertThat(detail.brandDocuments()).hasSize(1);
            assertThat(detail.brandDocuments().get(0).fileUrls())
                    .containsExactlyInAnyOrder("https://cdn/mat-truoc.jpg", "https://cdn/mat-sau.jpg");
        }

        @Test
        @DisplayName("document không có file đính kèm → fileUrls là danh sách rỗng")
        void getBrandReviewDetail_documentWithNoMedia_returnsEmptyFileUrls() {
            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));
            when(cinemaRepository.findByBrand_BrandIdAndIsPrimaryTrue(BRAND_ID)).thenReturn(Optional.empty());
            when(verificationMediaRepository.findAllByBrandDocument_IdIn(anyCollection())).thenReturn(List.of());

            BrandReviewDetailResponse detail = adminBrandService.getBrandReviewDetail(BRAND_ID);

            assertThat(detail.brandDocuments()).hasSize(1);
            assertThat(detail.brandDocuments().get(0).fileUrls()).isEmpty();
        }

        @Test
        @DisplayName("chỉ gọi batch query 1 lần cho tất cả brandDocuments (không có N+1)")
        void getBrandReviewDetail_multipleBrandDocs_onlyOneBatchQuery() {
            BrandDocument doc2 = BrandDocument.builder()
                    .id(UUID.randomUUID())
                    .brand(pendingBrand)
                    .documentType(BrandDocumentType.FILM_SCREENING_LICENSE)
                    .verificationStatus(VerificationStatus.PENDING)
                    .build();
            pendingBrand.setDocuments(new ArrayList<>(List.of(brandDoc, doc2)));

            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));
            when(cinemaRepository.findByBrand_BrandIdAndIsPrimaryTrue(BRAND_ID)).thenReturn(Optional.empty());
            when(verificationMediaRepository.findAllByBrandDocument_IdIn(anyCollection())).thenReturn(List.of());

            adminBrandService.getBrandReviewDetail(BRAND_ID);

            // Phải gọi đúng 1 lần batch query, không phải 1 lần per document
            verify(verificationMediaRepository, times(1)).findAllByBrandDocument_IdIn(anyCollection());
        }

        @Test
        @DisplayName("verificationStatus của từng brandDocument được map đúng vào DTO")
        void getBrandReviewDetail_verificationStatus_mappedCorrectly() {
            brandDoc.setVerificationStatus(VerificationStatus.VERIFIED);

            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));
            when(cinemaRepository.findByBrand_BrandIdAndIsPrimaryTrue(BRAND_ID)).thenReturn(Optional.empty());
            when(verificationMediaRepository.findAllByBrandDocument_IdIn(anyCollection())).thenReturn(List.of());

            BrandReviewDetailResponse detail = adminBrandService.getBrandReviewDetail(BRAND_ID);

            assertThat(detail.brandDocuments().get(0).verificationStatus())
                    .isEqualTo(VerificationStatus.VERIFIED);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // approveBrand
    // ─────────────────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("approveBrand")
    class ApproveBrandTests {

        private Role brandAdminRole;

        @BeforeEach
        void setUpRole() {
            brandAdminRole = new Role();
            brandAdminRole.setRoleId(UUID.randomUUID());
            brandAdminRole.setRoleName("BRAND_ADMIN");
        }

        @Test
        @DisplayName("brand PENDING, không có rạp chính → trả về response ACTIVE, brand status được cập nhật")
        void approveBrand_pendingBrand_returnsActiveResponse() {
            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));
            when(roleRepository.findByRoleName("BRAND_ADMIN")).thenReturn(Optional.of(brandAdminRole));

            BrandApproveResponse response = adminBrandService.approveBrand(BRAND_ID, admin);

            assertThat(response.brandId()).isEqualTo(BRAND_ID);
            assertThat(response.name()).isEqualTo("CGV Việt Nam");
            assertThat(response.status()).isEqualTo(BrandStatus.ACTIVE);
            assertThat(response.message()).isNotBlank();
            // Entity bị mutate đúng
            assertThat(pendingBrand.getStatus()).isEqualTo(BrandStatus.ACTIVE);
        }

        @Test
        @DisplayName("brand PENDING có rạp chính → cinema được set ACTIVE")
        void approveBrand_withPrimaryCinema_cinemaActivated() {
            Cinema cinema = Cinema.builder()
                    .cinemaId(CINEMA_ID)
                    .brand(pendingBrand)
                    .name("CGV Vincom")
                    .address("191 Bà Triệu")
                    .provinceName("Hà Nội")
                    .lat(BigDecimal.ZERO)
                    .longitude(BigDecimal.ZERO)
                    .status(CinemaStatus.PENDING)
                    .isPrimary(true)
                    .build();

            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));
            when(cinemaRepository.findByBrand_BrandIdAndIsPrimaryTrue(BRAND_ID)).thenReturn(Optional.of(cinema));
            when(roleRepository.findByRoleName("BRAND_ADMIN")).thenReturn(Optional.of(brandAdminRole));

            adminBrandService.approveBrand(BRAND_ID, admin);

            assertThat(cinema.getStatus()).isEqualTo(CinemaStatus.ACTIVE);
            verify(cinemaRepository).save(cinema);
        }

        @Test
        @DisplayName("có rạp chính → 2 audit logs được ghi (BRAND + CINEMA)")
        void approveBrand_withPrimaryCinema_twoAuditLogsWritten() {
            Cinema cinema = Cinema.builder()
                    .cinemaId(CINEMA_ID).brand(pendingBrand).name("CGV")
                    .address("A").provinceName("HN").lat(BigDecimal.ZERO).longitude(BigDecimal.ZERO)
                    .status(CinemaStatus.PENDING).isPrimary(true).build();

            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));
            when(cinemaRepository.findByBrand_BrandIdAndIsPrimaryTrue(BRAND_ID)).thenReturn(Optional.of(cinema));
            when(roleRepository.findByRoleName("BRAND_ADMIN")).thenReturn(Optional.of(brandAdminRole));

            adminBrandService.approveBrand(BRAND_ID, admin);

            ArgumentCaptor<StatusActionLog> logCaptor = ArgumentCaptor.forClass(StatusActionLog.class);
            verify(statusActionLogRepository, times(2)).save(logCaptor.capture());

            List<String> entityTypes = logCaptor.getAllValues().stream()
                    .map(StatusActionLog::getEntityType).toList();
            assertThat(entityTypes).containsExactlyInAnyOrder("BRAND", "CINEMA");
        }

        @Test
        @DisplayName("không có rạp chính → chỉ 1 audit log (BRAND), cinema không bị chạm")
        void approveBrand_noPrimaryCinema_onlyOneBrandAuditLog() {
            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));
            when(roleRepository.findByRoleName("BRAND_ADMIN")).thenReturn(Optional.of(brandAdminRole));
            // cinemaRepository trả về Optional.empty() theo mặc định

            adminBrandService.approveBrand(BRAND_ID, admin);

            ArgumentCaptor<StatusActionLog> logCaptor = ArgumentCaptor.forClass(StatusActionLog.class);
            verify(statusActionLogRepository).save(logCaptor.capture());
            assertThat(logCaptor.getValue().getEntityType()).isEqualTo("BRAND");
            assertThat(logCaptor.getValue().getNextStatus()).isEqualTo(BrandStatus.ACTIVE.name());
            assertThat(logCaptor.getValue().getActionBy()).isEqualTo(admin);

            verify(cinemaRepository, never()).save(any(Cinema.class));
        }

        @Test
        @DisplayName("brand không tồn tại → ném ERR_BRAND_NOT_FOUND (HTTP 404)")
        void approveBrand_brandNotFound_throwsNotFound() {
            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> adminBrandService.approveBrand(BRAND_ID, admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        AppException appEx = (AppException) ex;
                        assertThat(appEx.getCode()).isEqualTo("ERR_BRAND_NOT_FOUND");
                        assertThat(appEx.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    });

            verifyNoInteractions(brandDocumentRepository, cinemaRepository,
                    roleRepository, userRoleScopeRepository, statusActionLogRepository, eventPublisher);
        }

        @Test
        @DisplayName("brand đang ACTIVE → ném ERR_BRAND_NOT_PENDING (HTTP 400)")
        void approveBrand_brandAlreadyActive_throwsBadRequest() {
            pendingBrand.setStatus(BrandStatus.ACTIVE);
            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));

            assertThatThrownBy(() -> adminBrandService.approveBrand(BRAND_ID, admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        AppException appEx = (AppException) ex;
                        assertThat(appEx.getCode()).isEqualTo("ERR_BRAND_NOT_PENDING");
                        assertThat(appEx.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    });
        }

        @Test
        @DisplayName("brand đang DRAFT → ném ERR_BRAND_NOT_PENDING (HTTP 400)")
        void approveBrand_brandInDraft_throwsBadRequest() {
            pendingBrand.setStatus(BrandStatus.DRAFT);
            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));

            assertThatThrownBy(() -> adminBrandService.approveBrand(BRAND_ID, admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        AppException appEx = (AppException) ex;
                        assertThat(appEx.getCode()).isEqualTo("ERR_BRAND_NOT_PENDING");
                        assertThat(appEx.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    });
        }

        @Test
        @DisplayName("brand không có owner → ném ERR_BRAND_NO_OWNER (HTTP 400) trước khi thực hiện mutation")
        void approveBrand_ownerIsNull_throwsBadRequest() {
            pendingBrand.setOwner(null);
            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));

            assertThatThrownBy(() -> adminBrandService.approveBrand(BRAND_ID, admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        AppException appEx = (AppException) ex;
                        assertThat(appEx.getCode()).isEqualTo("ERR_BRAND_NO_OWNER");
                        assertThat(appEx.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    });

            // Không có gì bị lưu vào DB hay event được publish
            verifyNoInteractions(brandDocumentRepository, cinemaRepository,
                    roleRepository, userRoleScopeRepository, statusActionLogRepository, eventPublisher);
        }

        @Test
        @DisplayName("rạp chính đang MAINTENANCE (không phải PENDING) → ném ERR_CINEMA_NOT_PENDING (HTTP 400)")
        void approveBrand_cinemaNonPending_throwsBadRequest() {
            Cinema nonPendingCinema = Cinema.builder()
                    .cinemaId(CINEMA_ID).brand(pendingBrand).name("CGV")
                    .address("A").provinceName("HN").lat(BigDecimal.ZERO).longitude(BigDecimal.ZERO)
                    .status(CinemaStatus.MAINTENANCE).isPrimary(true).build();

            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));
            when(cinemaRepository.findByBrand_BrandIdAndIsPrimaryTrue(BRAND_ID)).thenReturn(Optional.of(nonPendingCinema));

            assertThatThrownBy(() -> adminBrandService.approveBrand(BRAND_ID, admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        AppException appEx = (AppException) ex;
                        assertThat(appEx.getCode()).isEqualTo("ERR_CINEMA_NOT_PENDING");
                        assertThat(appEx.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    });

            // Brand đã được set ACTIVE trước khi cinema throw, nhưng test đảm bảo cinema không bị save
            verify(cinemaRepository, never()).save(any(Cinema.class));
            verifyNoInteractions(roleRepository, userRoleScopeRepository, eventPublisher);
        }

        @Test
        @DisplayName("role BRAND_ADMIN không tồn tại trong DB → ném IllegalStateException")
        void approveBrand_brandAdminRoleNotFound_throwsIllegalState() {
            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));
            when(roleRepository.findByRoleName("BRAND_ADMIN")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> adminBrandService.approveBrand(BRAND_ID, admin))
                    .isInstanceOf(IllegalStateException.class);

            // Event không được publish khi exception xảy ra
            verifyNoInteractions(eventPublisher);
        }

        @Test
        @DisplayName("sau khi approve → Spring Event được publish với đúng brandId và ownerEmail")
        void approveBrand_publishesApprovedEventWithCorrectPayload() {
            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));
            when(roleRepository.findByRoleName("BRAND_ADMIN")).thenReturn(Optional.of(brandAdminRole));

            adminBrandService.approveBrand(BRAND_ID, admin);

            ArgumentCaptor<BrandApprovedEvent> eventCaptor = ArgumentCaptor.forClass(BrandApprovedEvent.class);
            verify(eventPublisher).publishEvent(eventCaptor.capture());
            assertThat(eventCaptor.getValue().brandId()).isEqualTo(BRAND_ID);
            // ownerEmail là email của owner (partner), không phải của admin actor
            assertThat(eventCaptor.getValue().ownerEmail()).isEqualTo("partner@test.com");
        }

        @Test
        @DisplayName("UserRoleScope được lưu với đúng user=owner, role=BRAND_ADMIN, brand scope; admin không bị assign")
        void approveBrand_userRoleScopeHasCorrectAttributes() {
            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));
            when(roleRepository.findByRoleName("BRAND_ADMIN")).thenReturn(Optional.of(brandAdminRole));

            // currentUser là admin (SUPER_ADMIN), nhưng scope phải được gán cho owner (partner)
            adminBrandService.approveBrand(BRAND_ID, admin);

            ArgumentCaptor<UserRoleScope> scopeCaptor = ArgumentCaptor.forClass(UserRoleScope.class);
            verify(userRoleScopeRepository).save(scopeCaptor.capture());
            UserRoleScope saved = scopeCaptor.getValue();
            assertThat(saved.getUser()).isEqualTo(owner);       // của chủ thương hiệu, không phải admin
            assertThat(saved.getRole()).isEqualTo(brandAdminRole);
            assertThat(saved.getBrand()).isEqualTo(pendingBrand);
            assertThat(saved.getCinema()).isNull();
        }

        @Test
        @DisplayName("owner đã có scope BRAND_ADMIN trước đó → không insert thêm (idempotent)")
        void approveBrand_scopeAlreadyExists_skipsSave() {
            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));
            when(roleRepository.findByRoleName("BRAND_ADMIN")).thenReturn(Optional.of(brandAdminRole));
            when(userRoleScopeRepository.existsByUser_UserIdAndRole_RoleNameAndBrand_BrandId(
                    OWNER_ID, "BRAND_ADMIN", BRAND_ID)).thenReturn(true);

            adminBrandService.approveBrand(BRAND_ID, admin);

            // save không được gọi vì scope đã tồn tại
            verify(userRoleScopeRepository, never()).save(any(UserRoleScope.class));
            // Event vẫn được publish (brand vẫn được activate)
            verify(eventPublisher).publishEvent(any(BrandApprovedEvent.class));
        }

        @Test
        @DisplayName("brand documents được set VERIFIED; verifiedBy là admin actor (không phải owner)")
        void approveBrand_brandDocumentsSetToVerified() {
            BrandDocument doc = BrandDocument.builder()
                    .id(UUID.randomUUID())
                    .brand(pendingBrand)
                    .documentType(BrandDocumentType.BUSINESS_REGISTRATION_CERTIFICATE)
                    .verificationStatus(VerificationStatus.PENDING)
                    .build();
            // Service dùng brand.getDocuments() (FETCH JOIN), không query brandDocumentRepository
            pendingBrand.setDocuments(new ArrayList<>(List.of(doc)));
            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));
            when(roleRepository.findByRoleName("BRAND_ADMIN")).thenReturn(Optional.of(brandAdminRole));

            adminBrandService.approveBrand(BRAND_ID, admin);

            assertThat(doc.getVerificationStatus()).isEqualTo(VerificationStatus.VERIFIED);
            assertThat(doc.getVerifiedBy()).isEqualTo(admin);  // admin actor, không phải owner
            assertThat(doc.getVerifiedAt()).isNotNull();
            verify(brandDocumentRepository).saveAll(List.of(doc));
            // Không gọi thêm query riêng — dùng collection đã fetch
            verify(brandDocumentRepository, never()).findAllByBrand_BrandId(any());
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // rejectBrand
    // ─────────────────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("rejectBrand")
    class RejectBrandTests {

        private static final String REJECT_REASON = "Giấy phép kinh doanh hết hạn, cần cung cấp bản mới.";

        @Test
        @DisplayName("brand PENDING → response trả về đúng, brand.status vẫn PENDING")
        void rejectBrand_pendingBrand_brandStatusRemainsAndResponseCorrect() {
            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));

            BrandRejectResponse response = adminBrandService.rejectBrand(BRAND_ID, REJECT_REASON, admin);

            assertThat(response.brandId()).isEqualTo(BRAND_ID);
            assertThat(response.name()).isEqualTo("CGV Việt Nam");
            assertThat(response.message()).contains(REJECT_REASON);
            // Brand không bị đổi status — đối tác có thể nộp lại
            assertThat(pendingBrand.getStatus()).isEqualTo(BrandStatus.PENDING);
        }

        @Test
        @DisplayName("brand documents được set REJECTED; documentNote=reason, verifiedBy=admin")
        void rejectBrand_brandDocumentsSetToRejected() {
            BrandDocument doc = BrandDocument.builder()
                    .id(UUID.randomUUID())
                    .brand(pendingBrand)
                    .documentType(BrandDocumentType.BUSINESS_REGISTRATION_CERTIFICATE)
                    .verificationStatus(VerificationStatus.PENDING)
                    .build();
            pendingBrand.setDocuments(new ArrayList<>(List.of(doc)));
            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));

            adminBrandService.rejectBrand(BRAND_ID, REJECT_REASON, admin);

            assertThat(doc.getVerificationStatus()).isEqualTo(VerificationStatus.REJECTED);
            assertThat(doc.getVerifiedBy()).isEqualTo(admin);
            assertThat(doc.getVerifiedAt()).isNotNull();
            assertThat(doc.getDocumentNote()).isEqualTo(REJECT_REASON);
            verify(brandDocumentRepository).saveAll(List.of(doc));
        }

        @Test
        @DisplayName("audit log ghi BRAND, PENDING→PENDING, actionReason=reason, actionBy=admin")
        void rejectBrand_auditLogSavedWithCorrectFields() {
            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));

            adminBrandService.rejectBrand(BRAND_ID, REJECT_REASON, admin);

            ArgumentCaptor<StatusActionLog> logCaptor = ArgumentCaptor.forClass(StatusActionLog.class);
            verify(statusActionLogRepository).save(logCaptor.capture());
            StatusActionLog log = logCaptor.getValue();
            assertThat(log.getEntityType()).isEqualTo("BRAND");
            assertThat(log.getEntityId()).isEqualTo(BRAND_ID);
            assertThat(log.getPreviousStatus()).isEqualTo(BrandStatus.PENDING.name());
            assertThat(log.getNextStatus()).isEqualTo(BrandStatus.PENDING.name());
            assertThat(log.getActionReason()).isEqualTo(REJECT_REASON);
            assertThat(log.getActionBy()).isEqualTo(admin);
        }

        @Test
        @DisplayName("sau khi reject → Spring Event được publish với đúng brandId, ownerEmail, reason")
        void rejectBrand_publishesRejectedEventWithCorrectPayload() {
            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));

            adminBrandService.rejectBrand(BRAND_ID, REJECT_REASON, admin);

            ArgumentCaptor<BrandRejectedEvent> eventCaptor = ArgumentCaptor.forClass(BrandRejectedEvent.class);
            verify(eventPublisher).publishEvent(eventCaptor.capture());
            BrandRejectedEvent event = eventCaptor.getValue();
            assertThat(event.brandId()).isEqualTo(BRAND_ID);
            assertThat(event.ownerEmail()).isEqualTo("partner@test.com"); // owner, không phải admin
            assertThat(event.reason()).isEqualTo(REJECT_REASON);
        }

        @Test
        @DisplayName("brand không có documents → saveAll được gọi với list rỗng, không có lỗi")
        void rejectBrand_noBrandDocuments_saveAllCalledWithEmptyList() {
            pendingBrand.setDocuments(new ArrayList<>());
            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));

            adminBrandService.rejectBrand(BRAND_ID, REJECT_REASON, admin);

            verify(brandDocumentRepository).saveAll(List.of());
            verify(eventPublisher).publishEvent(any(BrandRejectedEvent.class));
        }

        @Test
        @DisplayName("brand không tồn tại → ném ERR_BRAND_NOT_FOUND (HTTP 404)")
        void rejectBrand_brandNotFound_throwsNotFound() {
            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> adminBrandService.rejectBrand(BRAND_ID, REJECT_REASON, admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        assertThat(((AppException) ex).getCode()).isEqualTo("ERR_BRAND_NOT_FOUND");
                        assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    });

            verifyNoInteractions(brandDocumentRepository, statusActionLogRepository, eventPublisher);
        }

        @Test
        @DisplayName("reason null → ném ERR_REJECT_REASON_REQUIRED (HTTP 400) trước khi query DB")
        void rejectBrand_nullReason_throwsBadRequest() {
            assertThatThrownBy(() -> adminBrandService.rejectBrand(BRAND_ID, null, admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        assertThat(((AppException) ex).getCode()).isEqualTo("ERR_REJECT_REASON_REQUIRED");
                        assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    });

            verifyNoInteractions(brandRepository, brandDocumentRepository, statusActionLogRepository, eventPublisher);
        }

        @Test
        @DisplayName("reason blank (khoảng trắng) → ném ERR_REJECT_REASON_REQUIRED (HTTP 400)")
        void rejectBrand_blankReason_throwsBadRequest() {
            assertThatThrownBy(() -> adminBrandService.rejectBrand(BRAND_ID, "   ", admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        assertThat(((AppException) ex).getCode()).isEqualTo("ERR_REJECT_REASON_REQUIRED");
                        assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    });

            verifyNoInteractions(brandRepository, brandDocumentRepository, statusActionLogRepository, eventPublisher);
        }

        @Test
        @DisplayName("brand đang ACTIVE → ném ERR_BRAND_NOT_PENDING (HTTP 400)")
        void rejectBrand_brandAlreadyActive_throwsBadRequest() {
            pendingBrand.setStatus(BrandStatus.ACTIVE);
            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));

            assertThatThrownBy(() -> adminBrandService.rejectBrand(BRAND_ID, REJECT_REASON, admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        assertThat(((AppException) ex).getCode()).isEqualTo("ERR_BRAND_NOT_PENDING");
                        assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    });
        }

        @Test
        @DisplayName("brand đang DRAFT → ném ERR_BRAND_NOT_PENDING (HTTP 400)")
        void rejectBrand_brandInDraft_throwsBadRequest() {
            pendingBrand.setStatus(BrandStatus.DRAFT);
            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));

            assertThatThrownBy(() -> adminBrandService.rejectBrand(BRAND_ID, REJECT_REASON, admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        assertThat(((AppException) ex).getCode()).isEqualTo("ERR_BRAND_NOT_PENDING");
                        assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    });
        }

        @Test
        @DisplayName("brand không có owner → ném ERR_BRAND_NO_OWNER (HTTP 400) trước khi mutation")
        void rejectBrand_ownerIsNull_throwsBadRequest() {
            pendingBrand.setOwner(null);
            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));

            assertThatThrownBy(() -> adminBrandService.rejectBrand(BRAND_ID, REJECT_REASON, admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        assertThat(((AppException) ex).getCode()).isEqualTo("ERR_BRAND_NO_OWNER");
                        assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    });

            verifyNoInteractions(brandDocumentRepository, statusActionLogRepository, eventPublisher);
        }

        @Test
        @DisplayName("cinema không bị chạm khi reject (brand-level action, không phải cinema)")
        void rejectBrand_cinemaRepositoryNeverCalled() {
            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(pendingBrand));

            adminBrandService.rejectBrand(BRAND_ID, REJECT_REASON, admin);

            verifyNoInteractions(cinemaRepository, cinemaDocumentRepository);
        }
    }
}
