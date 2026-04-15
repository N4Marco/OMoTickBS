package com.n4marco.omotickbsserver.brand.service;

import com.n4marco.omotickbsserver.brand.dto.BrandReviewDetailResponse;
import com.n4marco.omotickbsserver.brand.dto.BrandReviewSummaryResponse;
import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandDocument;
import com.n4marco.omotickbsserver.brand.entity.BrandDocumentType;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;
import com.n4marco.omotickbsserver.brand.repository.BrandRepository;
import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocument;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocumentType;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;
import com.n4marco.omotickbsserver.cinema.repository.CinemaDocumentRepository;
import com.n4marco.omotickbsserver.cinema.repository.CinemaRepository;
import com.n4marco.omotickbsserver.shared.entity.MediaType;
import com.n4marco.omotickbsserver.shared.entity.VerificationMedia;
import com.n4marco.omotickbsserver.shared.entity.VerificationStatus;
import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.repository.VerificationMediaRepository;
import com.n4marco.omotickbsserver.user.entity.User;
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
    @Mock private CinemaRepository cinemaRepository;
    @Mock private CinemaDocumentRepository cinemaDocumentRepository;
    @Mock private VerificationMediaRepository verificationMediaRepository;

    @InjectMocks
    private AdminBrandService adminBrandService;

    // ─── Fixtures ─────────────────────────────────────────────────────────────

    private static final UUID BRAND_ID  = UUID.randomUUID();
    private static final UUID CINEMA_ID = UUID.randomUUID();
    private static final UUID OWNER_ID  = UUID.randomUUID();

    private User owner;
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
}
