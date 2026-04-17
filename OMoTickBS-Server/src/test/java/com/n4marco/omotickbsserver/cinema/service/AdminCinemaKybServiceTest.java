package com.n4marco.omotickbsserver.cinema.service;

import com.n4marco.omotickbsserver.brand.dto.CinemaDocumentDto;
import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;
import com.n4marco.omotickbsserver.cinema.dto.CinemaKybApproveResponse;
import com.n4marco.omotickbsserver.cinema.dto.CinemaKybDetailResponse;
import com.n4marco.omotickbsserver.cinema.dto.CinemaKybRejectResponse;
import com.n4marco.omotickbsserver.cinema.dto.CinemaKybSummaryResponse;
import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocument;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocumentType;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;
import com.n4marco.omotickbsserver.cinema.messaging.CinemaKybApprovedEvent;
import com.n4marco.omotickbsserver.cinema.messaging.CinemaKybRejectedEvent;
import com.n4marco.omotickbsserver.cinema.repository.CinemaDocumentRepository;
import com.n4marco.omotickbsserver.cinema.repository.CinemaRepository;
import com.n4marco.omotickbsserver.shared.entity.MediaType;
import com.n4marco.omotickbsserver.shared.entity.StatusActionLog;
import com.n4marco.omotickbsserver.shared.entity.VerificationMedia;
import com.n4marco.omotickbsserver.shared.entity.VerificationStatus;
import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.repository.StatusActionLogRepository;
import com.n4marco.omotickbsserver.shared.repository.VerificationMediaRepository;
import com.n4marco.omotickbsserver.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Unit tests cho AdminCinemaKybService (BE-029).
 * Mockito thuần; không cần Spring context hay DB thật.
 */
@ExtendWith(MockitoExtension.class)
class AdminCinemaKybServiceTest {

    @Mock private CinemaRepository cinemaRepository;
    @Mock private CinemaDocumentRepository cinemaDocumentRepository;
    @Mock private VerificationMediaRepository verificationMediaRepository;
    @Mock private StatusActionLogRepository statusActionLogRepository;
    @Mock private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private AdminCinemaKybService adminCinemaKybService;

    // ─── Fixtures ─────────────────────────────────────────────────────────────

    private static final UUID CINEMA_ID = UUID.randomUUID();
    private static final UUID BRAND_ID  = UUID.randomUUID();
    private static final UUID OWNER_ID  = UUID.randomUUID();
    private static final UUID ADMIN_ID  = UUID.randomUUID();

    private User owner;
    private User admin;
    private Brand activeBrand;
    private Cinema pendingCinema;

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

        activeBrand = Brand.builder()
                .brandId(BRAND_ID)
                .name("CGV Việt Nam")
                .logoUrl("https://cdn/logo.png")
                .description("Chuỗi rạp lớn nhất")
                .owner(owner)
                .status(BrandStatus.ACTIVE)
                .build();

        pendingCinema = Cinema.builder()
                .cinemaId(CINEMA_ID)
                .brand(activeBrand)
                .name("CGV Vincom Bà Triệu")
                .address("191 Bà Triệu, Hai Bà Trưng, Hà Nội")
                .provinceName("Hà Nội")
                .lat(new BigDecimal("21.01245678"))
                .longitude(new BigDecimal("105.84612345"))
                .status(CinemaStatus.PENDING)
                .isPrimary(false)
                .submittedAt(OffsetDateTime.now().minusDays(1))
                .build();
        pendingCinema.setDocuments(new ArrayList<>());
    }

    // ─────────────────────────────────────────────────────────────────────────
    // getKybQueue
    // ─────────────────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("getKybQueue")
    class GetKybQueueTests {

        @Test
        @DisplayName("có cinemas PENDING → trả về Page chứa summary response đúng thông tin brand/owner")
        void getKybQueue_withPendingCinemas_returnsMappedPage() {
            Pageable pageable = PageRequest.of(0, 20);
            Page<Cinema> cinemaPage = new PageImpl<>(List.of(pendingCinema), pageable, 1);
            when(cinemaRepository.findAllByStatusWithBrand(eq(CinemaStatus.PENDING), any(Pageable.class)))
                    .thenReturn(cinemaPage);

            Page<CinemaKybSummaryResponse> result = adminCinemaKybService.getKybQueue(CinemaStatus.PENDING, pageable);

            assertThat(result.getTotalElements()).isEqualTo(1);
            CinemaKybSummaryResponse summary = result.getContent().get(0);
            assertThat(summary.cinemaId()).isEqualTo(CINEMA_ID);
            assertThat(summary.name()).isEqualTo("CGV Vincom Bà Triệu");
            assertThat(summary.brandId()).isEqualTo(BRAND_ID);
            assertThat(summary.brandName()).isEqualTo("CGV Việt Nam");
            assertThat(summary.ownerEmail()).isEqualTo("partner@test.com");
            assertThat(summary.status()).isEqualTo(CinemaStatus.PENDING);
        }

        @Test
        @DisplayName("không có cinema nào → trả về Page rỗng")
        void getKybQueue_noCinemas_returnsEmptyPage() {
            Pageable pageable = PageRequest.of(0, 20);
            when(cinemaRepository.findAllByStatusWithBrand(eq(CinemaStatus.PENDING), any(Pageable.class)))
                    .thenReturn(Page.empty());

            Page<CinemaKybSummaryResponse> result = adminCinemaKybService.getKybQueue(CinemaStatus.PENDING, pageable);

            assertThat(result.isEmpty()).isTrue();
        }

        @Test
        @DisplayName("pageable không có sort → service áp dụng submittedAt ASC mặc định")
        void getKybQueue_unsortedPageable_appliesSubmittedAtAscSort() {
            Pageable unsorted = PageRequest.of(0, 20);
            when(cinemaRepository.findAllByStatusWithBrand(eq(CinemaStatus.PENDING), any(Pageable.class)))
                    .thenReturn(Page.empty());

            adminCinemaKybService.getKybQueue(CinemaStatus.PENDING, unsorted);

            Pageable expected = PageRequest.of(0, 20, Sort.by("submittedAt").ascending());
            verify(cinemaRepository).findAllByStatusWithBrand(CinemaStatus.PENDING, expected);
        }

        @Test
        @DisplayName("pageable đã có sort → service giữ nguyên sort của caller")
        void getKybQueue_sortedPageable_preservesCallerSort() {
            Sort callerSort = Sort.by("name").descending();
            Pageable sorted = PageRequest.of(0, 10, callerSort);
            when(cinemaRepository.findAllByStatusWithBrand(eq(CinemaStatus.PENDING), any(Pageable.class)))
                    .thenReturn(Page.empty());

            adminCinemaKybService.getKybQueue(CinemaStatus.PENDING, sorted);

            verify(cinemaRepository).findAllByStatusWithBrand(CinemaStatus.PENDING, sorted);
        }

        @Test
        @DisplayName("cinema không có brand owner (null) → ownerEmail trả về null thay vì NPE")
        void getKybQueue_cinemaWithoutOwner_returnsNullOwnerEmail() {
            activeBrand.setOwner(null);
            Pageable pageable = PageRequest.of(0, 20);
            when(cinemaRepository.findAllByStatusWithBrand(eq(CinemaStatus.PENDING), any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(pendingCinema)));

            Page<CinemaKybSummaryResponse> result = adminCinemaKybService.getKybQueue(CinemaStatus.PENDING, pageable);

            assertThat(result.getContent().get(0).ownerEmail()).isNull();
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // getKybDetail
    // ─────────────────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("getKybDetail")
    class GetKybDetailTests {

        private CinemaDocument cinemaDoc;

        @BeforeEach
        void setUpDocument() {
            cinemaDoc = CinemaDocument.builder()
                    .id(UUID.randomUUID())
                    .cinema(pendingCinema)
                    .documentType(CinemaDocumentType.FIRE_SAFETY_CERTIFICATE)
                    .documentNote(null)
                    .verificationStatus(VerificationStatus.PENDING)
                    .build();
            pendingCinema.setDocuments(new ArrayList<>(List.of(cinemaDoc)));
        }

        @Test
        @DisplayName("happy path: trả về đầy đủ thông tin cinema, brand, owner và documents")
        void getKybDetail_fullData_returnsCompleteResponse() {
            VerificationMedia media = VerificationMedia.builder()
                    .id(UUID.randomUUID())
                    .cinemaDocument(cinemaDoc)
                    .fileUrl("https://cdn/pccc.jpg")
                    .fileType(MediaType.IMAGE)
                    .build();

            when(cinemaRepository.findByIdWithBrandAndDocuments(CINEMA_ID)).thenReturn(Optional.of(pendingCinema));
            when(verificationMediaRepository.findAllByCinemaDocument_IdIn(anyCollection())).thenReturn(List.of(media));

            CinemaKybDetailResponse detail = adminCinemaKybService.getKybDetail(CINEMA_ID);

            assertThat(detail.cinemaId()).isEqualTo(CINEMA_ID);
            assertThat(detail.name()).isEqualTo("CGV Vincom Bà Triệu");
            assertThat(detail.brandId()).isEqualTo(BRAND_ID);
            assertThat(detail.brandName()).isEqualTo("CGV Việt Nam");
            assertThat(detail.ownerEmail()).isEqualTo("partner@test.com");
            assertThat(detail.ownerFullName()).isEqualTo("Nguyễn Đối Tác");
            assertThat(detail.documents()).hasSize(1);
            assertThat(detail.documents().get(0).documentType())
                    .isEqualTo(CinemaDocumentType.FIRE_SAFETY_CERTIFICATE);
            assertThat(detail.documents().get(0).fileUrls()).containsExactly("https://cdn/pccc.jpg");
        }

        @Test
        @DisplayName("cinema không tồn tại → ném ERR_CINEMA_NOT_FOUND (404)")
        void getKybDetail_cinemaNotFound_throwsNotFound() {
            when(cinemaRepository.findByIdWithBrandAndDocuments(CINEMA_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> adminCinemaKybService.getKybDetail(CINEMA_ID))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        AppException appEx = (AppException) ex;
                        assertThat(appEx.getCode()).isEqualTo("ERR_CINEMA_NOT_FOUND");
                        assertThat(appEx.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    });

            verifyNoInteractions(verificationMediaRepository);
        }

        @Test
        @DisplayName("cinema không có documents → trả về danh sách documents rỗng")
        void getKybDetail_noDocuments_returnsEmptyDocumentList() {
            pendingCinema.setDocuments(new ArrayList<>());
            when(cinemaRepository.findByIdWithBrandAndDocuments(CINEMA_ID)).thenReturn(Optional.of(pendingCinema));

            CinemaKybDetailResponse detail = adminCinemaKybService.getKybDetail(CINEMA_ID);

            assertThat(detail.documents()).isEmpty();
            verify(verificationMediaRepository, never()).findAllByCinemaDocument_IdIn(anyCollection());
        }

        @Test
        @DisplayName("document có nhiều file → fileUrls chứa đúng danh sách URL tương ứng")
        void getKybDetail_documentWithMultipleFiles_allUrlsGroupedCorrectly() {
            VerificationMedia media1 = VerificationMedia.builder()
                    .id(UUID.randomUUID()).cinemaDocument(cinemaDoc)
                    .fileUrl("https://cdn/mat-truoc.jpg").fileType(MediaType.IMAGE).build();
            VerificationMedia media2 = VerificationMedia.builder()
                    .id(UUID.randomUUID()).cinemaDocument(cinemaDoc)
                    .fileUrl("https://cdn/mat-sau.jpg").fileType(MediaType.IMAGE).build();

            when(cinemaRepository.findByIdWithBrandAndDocuments(CINEMA_ID)).thenReturn(Optional.of(pendingCinema));
            when(verificationMediaRepository.findAllByCinemaDocument_IdIn(anyCollection()))
                    .thenReturn(List.of(media1, media2));

            CinemaKybDetailResponse detail = adminCinemaKybService.getKybDetail(CINEMA_ID);

            assertThat(detail.documents().get(0).fileUrls())
                    .containsExactlyInAnyOrder("https://cdn/mat-truoc.jpg", "https://cdn/mat-sau.jpg");
        }

        @Test
        @DisplayName("chỉ gọi batch query 1 lần cho tất cả documents (không có N+1)")
        void getKybDetail_multipleDocuments_onlyOneBatchQuery() {
            CinemaDocument doc2 = CinemaDocument.builder()
                    .id(UUID.randomUUID()).cinema(pendingCinema)
                    .documentType(CinemaDocumentType.BRANCH_BUSINESS_CERTIFICATE)
                    .verificationStatus(VerificationStatus.PENDING).build();
            pendingCinema.setDocuments(new ArrayList<>(List.of(cinemaDoc, doc2)));

            when(cinemaRepository.findByIdWithBrandAndDocuments(CINEMA_ID)).thenReturn(Optional.of(pendingCinema));
            when(verificationMediaRepository.findAllByCinemaDocument_IdIn(anyCollection())).thenReturn(List.of());

            adminCinemaKybService.getKybDetail(CINEMA_ID);

            verify(verificationMediaRepository, times(1)).findAllByCinemaDocument_IdIn(anyCollection());
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // approveKyb
    // ─────────────────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("approveKyb")
    class ApproveKybTests {

        @Test
        @DisplayName("cinema PENDING → trả về response ACTIVE, status được cập nhật")
        void approveKyb_pendingCinema_returnsActiveResponse() {
            when(cinemaRepository.findByIdWithBrandAndDocuments(CINEMA_ID)).thenReturn(Optional.of(pendingCinema));
            when(cinemaDocumentRepository.findAllByCinema_CinemaIdAndDocumentNumberIsNotNull(CINEMA_ID))
                    .thenReturn(List.of());

            CinemaKybApproveResponse response = adminCinemaKybService.approveKyb(CINEMA_ID, admin);

            assertThat(response.cinemaId()).isEqualTo(CINEMA_ID);
            assertThat(response.name()).isEqualTo("CGV Vincom Bà Triệu");
            assertThat(response.status()).isEqualTo(CinemaStatus.ACTIVE);
            assertThat(response.message()).isNotBlank();
            assertThat(pendingCinema.getStatus()).isEqualTo(CinemaStatus.ACTIVE);
        }

        @Test
        @DisplayName("cinema không tồn tại → ném ERR_CINEMA_NOT_FOUND (404)")
        void approveKyb_cinemaNotFound_throwsNotFound() {
            when(cinemaRepository.findByIdWithBrandAndDocuments(CINEMA_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> adminCinemaKybService.approveKyb(CINEMA_ID, admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        AppException appEx = (AppException) ex;
                        assertThat(appEx.getCode()).isEqualTo("ERR_CINEMA_NOT_FOUND");
                        assertThat(appEx.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    });

            verifyNoInteractions(cinemaDocumentRepository, statusActionLogRepository, eventPublisher);
        }

        @Test
        @DisplayName("cinema không ở PENDING → ném ERR_CINEMA_NOT_PENDING (400)")
        void approveKyb_cinemaNotPending_throwsBadRequest() {
            pendingCinema.setStatus(CinemaStatus.ACTIVE);
            when(cinemaRepository.findByIdWithBrandAndDocuments(CINEMA_ID)).thenReturn(Optional.of(pendingCinema));

            assertThatThrownBy(() -> adminCinemaKybService.approveKyb(CINEMA_ID, admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        AppException appEx = (AppException) ex;
                        assertThat(appEx.getCode()).isEqualTo("ERR_CINEMA_NOT_PENDING");
                        assertThat(appEx.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    });
        }

        @Test
        @DisplayName("cinema PENDING có documents có số → documents được set VERIFIED với verifiedBy và verifiedAt")
        void approveKyb_pendingCinemaWithRequiredDocs_documentsVerified() {
            CinemaDocument doc = CinemaDocument.builder()
                    .id(UUID.randomUUID()).cinema(pendingCinema)
                    .documentType(CinemaDocumentType.FIRE_SAFETY_CERTIFICATE)
                    .documentNumber("PCCC-2024-001")
                    .verificationStatus(VerificationStatus.PENDING).build();

            when(cinemaRepository.findByIdWithBrandAndDocuments(CINEMA_ID)).thenReturn(Optional.of(pendingCinema));
            when(cinemaDocumentRepository.findAllByCinema_CinemaIdAndDocumentNumberIsNotNull(CINEMA_ID))
                    .thenReturn(List.of(doc));

            adminCinemaKybService.approveKyb(CINEMA_ID, admin);

            assertThat(doc.getVerificationStatus()).isEqualTo(VerificationStatus.VERIFIED);
            assertThat(doc.getVerifiedBy()).isEqualTo(admin);
            assertThat(doc.getVerifiedAt()).isNotNull();
            verify(cinemaDocumentRepository).saveAll(List.of(doc));
        }

        @Test
        @DisplayName("audit log được ghi với entityType CINEMA, PENDING→ACTIVE, actionBy là admin")
        void approveKyb_pendingCinema_writesAuditLog() {
            when(cinemaRepository.findByIdWithBrandAndDocuments(CINEMA_ID)).thenReturn(Optional.of(pendingCinema));
            when(cinemaDocumentRepository.findAllByCinema_CinemaIdAndDocumentNumberIsNotNull(CINEMA_ID))
                    .thenReturn(List.of());

            adminCinemaKybService.approveKyb(CINEMA_ID, admin);

            ArgumentCaptor<StatusActionLog> logCaptor = ArgumentCaptor.forClass(StatusActionLog.class);
            verify(statusActionLogRepository).save(logCaptor.capture());
            StatusActionLog log = logCaptor.getValue();
            assertThat(log.getEntityType()).isEqualTo("CINEMA");
            assertThat(log.getEntityId()).isEqualTo(CINEMA_ID);
            assertThat(log.getPreviousStatus()).isEqualTo("PENDING");
            assertThat(log.getNextStatus()).isEqualTo("ACTIVE");
            assertThat(log.getActionBy()).isEqualTo(admin);
        }

        @Test
        @DisplayName("publish CinemaKybApprovedEvent với đúng cinemaId, cinemaName, ownerEmail")
        void approveKyb_pendingCinema_publishesApprovedEvent() {
            when(cinemaRepository.findByIdWithBrandAndDocuments(CINEMA_ID)).thenReturn(Optional.of(pendingCinema));
            when(cinemaDocumentRepository.findAllByCinema_CinemaIdAndDocumentNumberIsNotNull(CINEMA_ID))
                    .thenReturn(List.of());

            adminCinemaKybService.approveKyb(CINEMA_ID, admin);

            ArgumentCaptor<CinemaKybApprovedEvent> eventCaptor = ArgumentCaptor.forClass(CinemaKybApprovedEvent.class);
            verify(eventPublisher).publishEvent(eventCaptor.capture());
            CinemaKybApprovedEvent event = eventCaptor.getValue();
            assertThat(event.cinemaId()).isEqualTo(CINEMA_ID);
            assertThat(event.cinemaName()).isEqualTo("CGV Vincom Bà Triệu");
            assertThat(event.ownerEmail()).isEqualTo("partner@test.com");
        }

        @Test
        @DisplayName("brand không có owner → ownerEmail trong event là null (không NPE)")
        void approveKyb_brandWithoutOwner_publishesEventWithNullEmail() {
            activeBrand.setOwner(null);
            when(cinemaRepository.findByIdWithBrandAndDocuments(CINEMA_ID)).thenReturn(Optional.of(pendingCinema));
            when(cinemaDocumentRepository.findAllByCinema_CinemaIdAndDocumentNumberIsNotNull(CINEMA_ID))
                    .thenReturn(List.of());

            adminCinemaKybService.approveKyb(CINEMA_ID, admin);

            ArgumentCaptor<CinemaKybApprovedEvent> eventCaptor = ArgumentCaptor.forClass(CinemaKybApprovedEvent.class);
            verify(eventPublisher).publishEvent(eventCaptor.capture());
            assertThat(eventCaptor.getValue().ownerEmail()).isNull();
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // rejectKyb
    // ─────────────────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("rejectKyb")
    class RejectKybTests {

        private static final String REJECT_REASON = "Thiếu giấy phép PCCC còn hiệu lực.";

        @Test
        @DisplayName("cinema PENDING → Cinema giữ nguyên PENDING, trả về response hợp lệ")
        void rejectKyb_pendingCinema_cinemaRemainsPlending() {
            when(cinemaRepository.findByIdWithBrandAndDocuments(CINEMA_ID)).thenReturn(Optional.of(pendingCinema));
            when(cinemaDocumentRepository.findAllByCinema_CinemaId(CINEMA_ID)).thenReturn(List.of());

            CinemaKybRejectResponse response = adminCinemaKybService.rejectKyb(CINEMA_ID, REJECT_REASON, admin);

            assertThat(response.cinemaId()).isEqualTo(CINEMA_ID);
            assertThat(response.name()).isEqualTo("CGV Vincom Bà Triệu");
            assertThat(response.message()).contains(REJECT_REASON);
            // Status không thay đổi
            assertThat(pendingCinema.getStatus()).isEqualTo(CinemaStatus.PENDING);
        }

        @Test
        @DisplayName("cinema không tồn tại → ném ERR_CINEMA_NOT_FOUND (404)")
        void rejectKyb_cinemaNotFound_throwsNotFound() {
            when(cinemaRepository.findByIdWithBrandAndDocuments(CINEMA_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> adminCinemaKybService.rejectKyb(CINEMA_ID, REJECT_REASON, admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        AppException appEx = (AppException) ex;
                        assertThat(appEx.getCode()).isEqualTo("ERR_CINEMA_NOT_FOUND");
                        assertThat(appEx.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    });
        }

        @Test
        @DisplayName("cinema không ở PENDING → ném ERR_CINEMA_NOT_PENDING (400)")
        void rejectKyb_cinemaNotPending_throwsBadRequest() {
            pendingCinema.setStatus(CinemaStatus.ACTIVE);
            when(cinemaRepository.findByIdWithBrandAndDocuments(CINEMA_ID)).thenReturn(Optional.of(pendingCinema));

            assertThatThrownBy(() -> adminCinemaKybService.rejectKyb(CINEMA_ID, REJECT_REASON, admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        AppException appEx = (AppException) ex;
                        assertThat(appEx.getCode()).isEqualTo("ERR_CINEMA_NOT_PENDING");
                        assertThat(appEx.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    });
        }

        @Test
        @DisplayName("reason null → ném ERR_REJECT_REASON_REQUIRED (400) trước khi truy cập DB")
        void rejectKyb_nullReason_throwsBadRequestBeforeDbAccess() {
            assertThatThrownBy(() -> adminCinemaKybService.rejectKyb(CINEMA_ID, null, admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        AppException appEx = (AppException) ex;
                        assertThat(appEx.getCode()).isEqualTo("ERR_REJECT_REASON_REQUIRED");
                        assertThat(appEx.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    });

            verifyNoInteractions(cinemaRepository, cinemaDocumentRepository,
                    statusActionLogRepository, eventPublisher);
        }

        @Test
        @DisplayName("reason blank → ném ERR_REJECT_REASON_REQUIRED (400)")
        void rejectKyb_blankReason_throwsBadRequest() {
            assertThatThrownBy(() -> adminCinemaKybService.rejectKyb(CINEMA_ID, "   ", admin))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getCode())
                            .isEqualTo("ERR_REJECT_REASON_REQUIRED"));
        }

        @Test
        @DisplayName("cinema PENDING có documents → tất cả documents được set REJECTED kèm lý do")
        void rejectKyb_pendingCinemaWithDocs_allDocsRejected() {
            CinemaDocument doc1 = CinemaDocument.builder()
                    .id(UUID.randomUUID()).cinema(pendingCinema)
                    .documentType(CinemaDocumentType.FIRE_SAFETY_CERTIFICATE)
                    .documentNumber("PCCC-001")
                    .verificationStatus(VerificationStatus.PENDING).build();
            CinemaDocument doc2 = CinemaDocument.builder()
                    .id(UUID.randomUUID()).cinema(pendingCinema)
                    .documentType(CinemaDocumentType.BRANCH_BUSINESS_CERTIFICATE)
                    .documentNumber("ĐKDN-001")
                    .verificationStatus(VerificationStatus.PENDING).build();

            when(cinemaRepository.findByIdWithBrandAndDocuments(CINEMA_ID)).thenReturn(Optional.of(pendingCinema));
            when(cinemaDocumentRepository.findAllByCinema_CinemaId(CINEMA_ID)).thenReturn(List.of(doc1, doc2));

            adminCinemaKybService.rejectKyb(CINEMA_ID, REJECT_REASON, admin);

            assertThat(doc1.getVerificationStatus()).isEqualTo(VerificationStatus.REJECTED);
            assertThat(doc1.getDocumentNote()).isEqualTo(REJECT_REASON);
            assertThat(doc1.getVerifiedBy()).isEqualTo(admin);
            assertThat(doc2.getVerificationStatus()).isEqualTo(VerificationStatus.REJECTED);
            assertThat(doc2.getDocumentNote()).isEqualTo(REJECT_REASON);
            verify(cinemaDocumentRepository).saveAll(List.of(doc1, doc2));
        }

        @Test
        @DisplayName("audit log được ghi với PENDING→PENDING kèm actionReason")
        void rejectKyb_pendingCinema_writesAuditLogWithReason() {
            when(cinemaRepository.findByIdWithBrandAndDocuments(CINEMA_ID)).thenReturn(Optional.of(pendingCinema));
            when(cinemaDocumentRepository.findAllByCinema_CinemaId(CINEMA_ID)).thenReturn(List.of());

            adminCinemaKybService.rejectKyb(CINEMA_ID, REJECT_REASON, admin);

            ArgumentCaptor<StatusActionLog> logCaptor = ArgumentCaptor.forClass(StatusActionLog.class);
            verify(statusActionLogRepository).save(logCaptor.capture());
            StatusActionLog log = logCaptor.getValue();
            assertThat(log.getEntityType()).isEqualTo("CINEMA");
            assertThat(log.getEntityId()).isEqualTo(CINEMA_ID);
            assertThat(log.getPreviousStatus()).isEqualTo("PENDING");
            assertThat(log.getNextStatus()).isEqualTo("PENDING");
            assertThat(log.getActionReason()).isEqualTo(REJECT_REASON);
            assertThat(log.getActionBy()).isEqualTo(admin);
        }

        @Test
        @DisplayName("publish CinemaKybRejectedEvent với đúng cinemaId, cinemaName, ownerEmail và reason")
        void rejectKyb_pendingCinema_publishesRejectedEvent() {
            when(cinemaRepository.findByIdWithBrandAndDocuments(CINEMA_ID)).thenReturn(Optional.of(pendingCinema));
            when(cinemaDocumentRepository.findAllByCinema_CinemaId(CINEMA_ID)).thenReturn(List.of());

            adminCinemaKybService.rejectKyb(CINEMA_ID, REJECT_REASON, admin);

            ArgumentCaptor<CinemaKybRejectedEvent> eventCaptor = ArgumentCaptor.forClass(CinemaKybRejectedEvent.class);
            verify(eventPublisher).publishEvent(eventCaptor.capture());
            CinemaKybRejectedEvent event = eventCaptor.getValue();
            assertThat(event.cinemaId()).isEqualTo(CINEMA_ID);
            assertThat(event.cinemaName()).isEqualTo("CGV Vincom Bà Triệu");
            assertThat(event.ownerEmail()).isEqualTo("partner@test.com");
            assertThat(event.reason()).isEqualTo(REJECT_REASON);
        }

        @Test
        @DisplayName("brand không có owner → ownerEmail trong event là null (không NPE)")
        void rejectKyb_brandWithoutOwner_publishesEventWithNullEmail() {
            activeBrand.setOwner(null);
            when(cinemaRepository.findByIdWithBrandAndDocuments(CINEMA_ID)).thenReturn(Optional.of(pendingCinema));
            when(cinemaDocumentRepository.findAllByCinema_CinemaId(CINEMA_ID)).thenReturn(List.of());

            adminCinemaKybService.rejectKyb(CINEMA_ID, REJECT_REASON, admin);

            ArgumentCaptor<CinemaKybRejectedEvent> eventCaptor = ArgumentCaptor.forClass(CinemaKybRejectedEvent.class);
            verify(eventPublisher).publishEvent(eventCaptor.capture());
            assertThat(eventCaptor.getValue().ownerEmail()).isNull();
        }
    }
}
