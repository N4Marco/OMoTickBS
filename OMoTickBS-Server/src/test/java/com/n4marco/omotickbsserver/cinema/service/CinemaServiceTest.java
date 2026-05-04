package com.n4marco.omotickbsserver.cinema.service;

import com.n4marco.omotickbsserver.brand.dto.DocumentUploadResponse;
import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;
import com.n4marco.omotickbsserver.brand.repository.BrandRepository;
import com.n4marco.omotickbsserver.cinema.dto.CinemaResponse;
import com.n4marco.omotickbsserver.cinema.dto.CreateCinemaRequest;
import com.n4marco.omotickbsserver.cinema.dto.CreateCinemaResponse;
import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocument;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocumentType;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;
import com.n4marco.omotickbsserver.cinema.repository.CinemaDocumentRepository;
import com.n4marco.omotickbsserver.cinema.repository.CinemaRepository;
import com.n4marco.omotickbsserver.mapping.service.MapboxService;
import com.n4marco.omotickbsserver.shared.entity.MediaType;
import com.n4marco.omotickbsserver.shared.entity.VerificationMedia;
import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.repository.VerificationMediaRepository;
import com.n4marco.omotickbsserver.upload.service.CloudinaryService;
import com.n4marco.omotickbsserver.user.entity.Role;
import com.n4marco.omotickbsserver.user.entity.User;
import com.n4marco.omotickbsserver.user.entity.UserRoleScope;
import com.n4marco.omotickbsserver.user.repository.UserRoleScopeRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Unit tests cho CinemaService — createDraft, uploadDocuments, submitCinema.
 * Mockito thuần; không cần Spring context hay DB thật.
 */
@ExtendWith(MockitoExtension.class)
class CinemaServiceTest {

    @Mock private BrandRepository brandRepository;
    @Mock private CinemaRepository cinemaRepository;
    @Mock private CinemaDocumentRepository cinemaDocumentRepository;
    @Mock private VerificationMediaRepository verificationMediaRepository;
    @Mock private UserRoleScopeRepository userRoleScopeRepository;
    @Mock private CloudinaryService cloudinaryService;
    @Mock private MapboxService mapboxService;
    @Mock private StringRedisTemplate redisTemplate;
    @Mock private ObjectMapper objectMapper;
    @Mock private org.springframework.data.redis.core.ValueOperations<String, String> valueOps;

    @InjectMocks
    private CinemaService cinemaService;

    // ─── Fixtures ─────────────────────────────────────────────────────────────

    private static final UUID BRAND_ID    = UUID.randomUUID();
    private static final UUID CINEMA_ID   = UUID.randomUUID();
    private static final UUID OWNER_ID    = UUID.randomUUID();
    private static final UUID ADMIN_ID    = UUID.randomUUID();
    private static final UUID STRANGER_ID = UUID.randomUUID();

    private User owner;
    private User brandAdmin;
    private User superAdmin;
    private User stranger;

    private Brand draftBrand;
    private Brand activeBrand;
    private Brand pendingBrand;

    private Cinema draftCinema;
    private CreateCinemaRequest validRequest;

    @BeforeEach
    void setUp() {
        // Redis template stubs
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOps);
        lenient().when(valueOps.get(anyString())).thenReturn(null);

        // owner — chủ brand (không có SUPER_ADMIN)
        Role memberRole = new Role();
        memberRole.setRoleName("MEMBER");
        memberRole.setPermissions(Set.of());
        UserRoleScope memberScope = new UserRoleScope();
        memberScope.setRole(memberRole);

        owner = User.builder()
                .userId(OWNER_ID)
                .email("owner@test.com")
                .fullName("Brand Owner")
                .passwordHash("hashed")
                .isActive(true)
                .build();
        owner.setRoleScopes(List.of(memberScope));

        // brandAdmin — user có BRAND_ADMIN scope (không phải owner, không phải super admin)
        Role brandAdminRole = new Role();
        brandAdminRole.setRoleName("BRAND_ADMIN");
        brandAdminRole.setPermissions(Set.of());
        UserRoleScope brandAdminScope = new UserRoleScope();
        brandAdminScope.setRole(brandAdminRole);

        brandAdmin = User.builder()
                .userId(ADMIN_ID)
                .email("brandadmin@test.com")
                .fullName("Brand Admin")
                .passwordHash("hashed")
                .isActive(true)
                .build();
        brandAdmin.setRoleScopes(List.of(brandAdminScope));

        // superAdmin — user với ROLE_SUPER_ADMIN
        Role superAdminRole = new Role();
        superAdminRole.setRoleName("SUPER_ADMIN");
        superAdminRole.setPermissions(Set.of());
        UserRoleScope superAdminScope = new UserRoleScope();
        superAdminScope.setRole(superAdminRole);

        superAdmin = User.builder()
                .userId(UUID.randomUUID())
                .email("superadmin@test.com")
                .fullName("Super Admin")
                .passwordHash("hashed")
                .isActive(true)
                .build();
        superAdmin.setRoleScopes(List.of(superAdminScope));

        // stranger — không phải owner, không có scope liên quan
        stranger = User.builder()
                .userId(STRANGER_ID)
                .email("stranger@test.com")
                .fullName("Stranger")
                .passwordHash("hashed")
                .isActive(true)
                .build();
        stranger.setRoleScopes(List.of(memberScope));

        // Brands
        draftBrand = Brand.builder()
                .brandId(BRAND_ID).name("CGV Việt Nam")
                .logoUrl("https://cdn/logo.png").description("Chuỗi rạp")
                .owner(owner).status(BrandStatus.DRAFT).build();
        draftBrand.setDocuments(List.of());
        draftBrand.setRoleScopes(List.of());

        activeBrand = Brand.builder()
                .brandId(BRAND_ID).name("CGV Việt Nam")
                .logoUrl("https://cdn/logo.png").description("Chuỗi rạp")
                .owner(owner).status(BrandStatus.ACTIVE).build();
        activeBrand.setDocuments(List.of());
        activeBrand.setRoleScopes(List.of());

        pendingBrand = Brand.builder()
                .brandId(BRAND_ID).name("CGV Việt Nam")
                .logoUrl("https://cdn/logo.png").description("Chuỗi rạp")
                .owner(owner).status(BrandStatus.PENDING).build();
        pendingBrand.setDocuments(List.of());
        pendingBrand.setRoleScopes(List.of());

        // Cinema ở trạng thái DRAFT (dùng cho uploadDocuments + submitCinema)
        draftCinema = Cinema.builder()
                .cinemaId(CINEMA_ID)
                .brand(activeBrand)
                .name("CGV Hà Nội")
                .address("123 Tràng Tiền")
                .provinceName("Hà Nội")
                .lat(new BigDecimal("21.0285"))
                .longitude(new BigDecimal("105.8542"))
                .status(CinemaStatus.DRAFT)
                .isPrimary(false)
                .build();

        validRequest = new CreateCinemaRequest(
                "CGV Hà Nội", "123 Tràng Tiền, Hoàn Kiếm", "Hà Nội",
                new BigDecimal("21.0285"), new BigDecimal("105.8542"));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // createDraft
    // ─────────────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("createDraft")
    class CreateDraftTests {

        @Test
        @DisplayName("Brand DRAFT + chủ brand, chưa có rạp → cinema DRAFT, is_primary=true")
        void createDraft_draftBrand_owner_firstCinema_isDraftIsPrimary() {
            // Arrange
            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(draftBrand));
            when(cinemaRepository.existsByBrand_BrandId(BRAND_ID)).thenReturn(false);
            when(cinemaRepository.save(any(Cinema.class))).thenAnswer(inv -> {
                Cinema c = inv.getArgument(0);
                c.setCinemaId(CINEMA_ID);
                return c;
            });

            // Act
            CreateCinemaResponse result = cinemaService.createDraft(BRAND_ID, validRequest, owner);

            // Assert
            assertThat(result.cinemaId()).isEqualTo(CINEMA_ID);
            assertThat(result.name()).isEqualTo("CGV Hà Nội");
            assertThat(result.status()).isEqualTo(CinemaStatus.DRAFT);
            assertThat(result.isPrimary()).isTrue();

            ArgumentCaptor<Cinema> captor = ArgumentCaptor.forClass(Cinema.class);
            verify(cinemaRepository).save(captor.capture());
            assertThat(captor.getValue().getStatus()).isEqualTo(CinemaStatus.DRAFT);
            assertThat(captor.getValue().isPrimary()).isTrue();
            assertThat(captor.getValue().getBrand()).isEqualTo(draftBrand);
        }

        @Test
        @DisplayName("Brand ACTIVE + BRAND_ADMIN có scope, đã có rạp → cinema DRAFT, is_primary=false")
        void createDraft_activeBrand_brandAdmin_hasPrimary_isDraftNotPrimary() {
            // Arrange
            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(activeBrand));
            when(userRoleScopeRepository
                    .existsByUser_UserIdAndRole_RoleNameAndBrand_BrandId(ADMIN_ID, "BRAND_ADMIN", BRAND_ID))
                    .thenReturn(true);
            when(cinemaRepository.existsByBrand_BrandId(BRAND_ID)).thenReturn(true);
            when(cinemaRepository.save(any(Cinema.class))).thenAnswer(inv -> {
                Cinema c = inv.getArgument(0);
                c.setCinemaId(CINEMA_ID);
                return c;
            });

            // Act
            CreateCinemaResponse result = cinemaService.createDraft(BRAND_ID, validRequest, brandAdmin);

            // Assert
            assertThat(result.status()).isEqualTo(CinemaStatus.DRAFT);
            assertThat(result.isPrimary()).isFalse();
        }

        @Test
        @DisplayName("Brand không tồn tại → ERR_BRAND_NOT_FOUND (404)")
        void createDraft_brandNotFound_throwsNotFound() {
            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cinemaService.createDraft(BRAND_ID, validRequest, owner))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        assertThat(((AppException) ex).getCode()).isEqualTo("ERR_BRAND_NOT_FOUND");
                        assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    });

            verify(cinemaRepository, never()).save(any());
        }

        @Test
        @DisplayName("Brand đang PENDING → ném ERR_BRAND_PENDING_REVIEW (400)")
        void createDraft_brandPending_throwsBrandPendingReview() {
            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(pendingBrand));

            assertThatThrownBy(() -> cinemaService.createDraft(BRAND_ID, validRequest, owner))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        assertThat(((AppException) ex).getCode()).isEqualTo("ERR_BRAND_PENDING_REVIEW");
                        assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    });

            verify(cinemaRepository, never()).save(any());
        }

        @Test
        @DisplayName("Không phải owner và không có BRAND_ADMIN scope → ERR_FORBIDDEN (403)")
        void createDraft_notOwnerNoScope_throwsForbidden() {
            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(activeBrand));
            when(userRoleScopeRepository
                    .existsByUser_UserIdAndRole_RoleNameAndBrand_BrandId(STRANGER_ID, "BRAND_ADMIN", BRAND_ID))
                    .thenReturn(false);

            assertThatThrownBy(() -> cinemaService.createDraft(BRAND_ID, validRequest, stranger))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        assertThat(((AppException) ex).getCode()).isEqualTo("ERR_FORBIDDEN");
                        assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
                    });

            verify(cinemaRepository, never()).save(any());
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // uploadDocuments
    // ─────────────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("uploadDocuments")
    class UploadDocumentsTests {

        /** Stub tìm cinema hợp lệ (owner là chủ brand). */
        private void stubCinemaFound() {
            when(cinemaRepository.findById(CINEMA_ID)).thenReturn(Optional.of(draftCinema));
        }

        @Test
        @DisplayName("2 files khác documentType → 2 CinemaDocument, 2 VerificationMedia, trả về documentIds")
        void uploadDocuments_twoDifferentTypes_savesDocAndMedia() {
            // Arrange
            MockMultipartFile pdf = new MockMultipartFile(
                    "files", "cert.pdf", "application/pdf", "pdf".getBytes());
            MockMultipartFile img = new MockMultipartFile(
                    "files", "fire.jpg", "image/jpeg", "img".getBytes());

            List<String> types = List.of(
                    CinemaDocumentType.BRANCH_BUSINESS_CERTIFICATE.name(),
                    CinemaDocumentType.FIRE_SAFETY_CERTIFICATE.name());

            stubCinemaFound();
            when(cinemaDocumentRepository.findByCinemaAndDocumentType(any(), any()))
                    .thenReturn(Optional.empty());
            when(cinemaDocumentRepository.save(any(CinemaDocument.class))).thenAnswer(inv -> {
                CinemaDocument d = inv.getArgument(0);
                d.setId(UUID.randomUUID());
                return d;
            });
            when(verificationMediaRepository.save(any(VerificationMedia.class)))
                    .thenAnswer(inv -> inv.getArgument(0));
            when(cloudinaryService.uploadFile(any(), anyString()))
                    .thenReturn("https://cdn/cert.pdf")
                    .thenReturn("https://cdn/fire.jpg");

            // Act
            DocumentUploadResponse result = cinemaService.uploadDocuments(
                    CINEMA_ID, List.of(pdf, img), types, null, owner);

            // Assert
            verify(cloudinaryService, times(2)).uploadFile(any(), eq("cinemas/documents"));
            verify(cinemaDocumentRepository, times(2)).save(any(CinemaDocument.class));
            verify(verificationMediaRepository, times(2)).save(any(VerificationMedia.class));
            assertThat(result.documentIds()).hasSize(2);

            // Kiểm tra fileType
            ArgumentCaptor<VerificationMedia> mediaCaptor = ArgumentCaptor.forClass(VerificationMedia.class);
            verify(verificationMediaRepository, times(2)).save(mediaCaptor.capture());
            assertThat(mediaCaptor.getAllValues()).extracting(VerificationMedia::getFileType)
                    .containsExactlyInAnyOrder(MediaType.PDF, MediaType.IMAGE);
        }

        @Test
        @DisplayName("2 files cùng documentType → 1 CinemaDocument (cache), 2 VerificationMedia")
        void uploadDocuments_sameDocumentType_oneDocumentTwoMedia() {
            // Arrange
            MockMultipartFile p1 = new MockMultipartFile("files", "p1.jpg", "image/jpeg", "i1".getBytes());
            MockMultipartFile p2 = new MockMultipartFile("files", "p2.jpg", "image/jpeg", "i2".getBytes());

            List<String> types = List.of(
                    CinemaDocumentType.BRANCH_BUSINESS_CERTIFICATE.name(),
                    CinemaDocumentType.BRANCH_BUSINESS_CERTIFICATE.name());

            stubCinemaFound();
            // Lần đầu: không có trong DB → tạo mới; lần sau: dùng cache → không gọi thêm
            when(cinemaDocumentRepository.findByCinemaAndDocumentType(any(), any()))
                    .thenReturn(Optional.empty());
            when(cinemaDocumentRepository.save(any(CinemaDocument.class))).thenAnswer(inv -> {
                CinemaDocument d = inv.getArgument(0);
                if (d.getId() == null) d.setId(UUID.randomUUID());
                return d;
            });
            when(verificationMediaRepository.save(any(VerificationMedia.class)))
                    .thenAnswer(inv -> inv.getArgument(0));
            when(cloudinaryService.uploadFile(any(), anyString()))
                    .thenReturn("https://cdn/p1.jpg")
                    .thenReturn("https://cdn/p2.jpg");

            // Act
            DocumentUploadResponse result = cinemaService.uploadDocuments(
                    CINEMA_ID, List.of(p1, p2), types, null, owner);

            // Assert — 1 loại tài liệu → CinemaDocument được save mỗi vòng (2 lần), 2 VerificationMedia
            // Service gọi save() mỗi lượt file để persist note, dù doc đã có trong cache
            verify(cinemaDocumentRepository, times(2)).save(any(CinemaDocument.class));
            verify(verificationMediaRepository, times(2)).save(any(VerificationMedia.class));
            assertThat(result.documentIds()).hasSize(1);
        }

        @Test
        @DisplayName("File đã có CinemaDocument trong DB → upsert (không tạo duplicate)")
        void uploadDocuments_existingCinemaDocument_upserts() {
            // Arrange
            MockMultipartFile img = new MockMultipartFile("files", "cert.jpg", "image/jpeg", "i".getBytes());
            List<String> types = List.of(CinemaDocumentType.BRANCH_BUSINESS_CERTIFICATE.name());

            CinemaDocument existing = CinemaDocument.builder()
                    .id(UUID.randomUUID())
                    .cinema(draftCinema)
                    .documentType(CinemaDocumentType.BRANCH_BUSINESS_CERTIFICATE)
                    .build();

            stubCinemaFound();
            when(cinemaDocumentRepository.findByCinemaAndDocumentType(
                    eq(draftCinema), eq(CinemaDocumentType.BRANCH_BUSINESS_CERTIFICATE)))
                    .thenReturn(Optional.of(existing));
            when(cinemaDocumentRepository.save(any(CinemaDocument.class))).thenAnswer(inv -> inv.getArgument(0));
            when(verificationMediaRepository.save(any(VerificationMedia.class))).thenAnswer(inv -> inv.getArgument(0));
            when(cloudinaryService.uploadFile(any(), anyString())).thenReturn("https://cdn/cert.jpg");

            // Act
            cinemaService.uploadDocuments(CINEMA_ID, List.of(img), types, null, owner);

            // Assert — save được gọi với entity đã có ID (upsert, không tạo mới)
            ArgumentCaptor<CinemaDocument> docCaptor = ArgumentCaptor.forClass(CinemaDocument.class);
            verify(cinemaDocumentRepository).save(docCaptor.capture());
            assertThat(docCaptor.getValue().getId()).isEqualTo(existing.getId());
        }

        @Test
        @DisplayName("Note theo documentType được ghi vào CinemaDocument")
        void uploadDocuments_withNote_setsDocumentNote() {
            // Arrange
            MockMultipartFile pdf = new MockMultipartFile("files", "cert.pdf", "application/pdf", "p".getBytes());
            List<String> types = List.of(CinemaDocumentType.BRANCH_BUSINESS_CERTIFICATE.name());
            Map<String, String> notes = Map.of(
                    CinemaDocumentType.BRANCH_BUSINESS_CERTIFICATE.name(), "Đăng ký chi nhánh HN");

            stubCinemaFound();
            when(cinemaDocumentRepository.findByCinemaAndDocumentType(any(), any()))
                    .thenReturn(Optional.empty());
            when(cinemaDocumentRepository.save(any(CinemaDocument.class))).thenAnswer(inv -> {
                CinemaDocument d = inv.getArgument(0);
                d.setId(UUID.randomUUID());
                return d;
            });
            when(verificationMediaRepository.save(any(VerificationMedia.class))).thenAnswer(inv -> inv.getArgument(0));
            when(cloudinaryService.uploadFile(any(), anyString())).thenReturn("https://cdn/cert.pdf");

            // Act
            cinemaService.uploadDocuments(CINEMA_ID, List.of(pdf), types, notes, owner);

            // Assert
            ArgumentCaptor<CinemaDocument> docCaptor = ArgumentCaptor.forClass(CinemaDocument.class);
            verify(cinemaDocumentRepository).save(docCaptor.capture());
            assertThat(docCaptor.getValue().getDocumentNote()).isEqualTo("Đăng ký chi nhánh HN");
        }

        @Test
        @DisplayName("File PDF (application/pdf) → fileType = PDF")
        void uploadDocuments_pdfMimeType_savesMediaTypePdf() {
            // Arrange
            MockMultipartFile pdf = new MockMultipartFile("files", "doc.pdf", "application/pdf", "p".getBytes());
            List<String> types = List.of(CinemaDocumentType.BRANCH_BUSINESS_CERTIFICATE.name());

            stubCinemaFound();
            when(cinemaDocumentRepository.findByCinemaAndDocumentType(any(), any())).thenReturn(Optional.empty());
            when(cinemaDocumentRepository.save(any(CinemaDocument.class))).thenAnswer(inv -> {
                CinemaDocument d = inv.getArgument(0);
                d.setId(UUID.randomUUID());
                return d;
            });
            when(verificationMediaRepository.save(any(VerificationMedia.class))).thenAnswer(inv -> inv.getArgument(0));
            when(cloudinaryService.uploadFile(any(), anyString())).thenReturn("https://cdn/doc.pdf");

            // Act
            cinemaService.uploadDocuments(CINEMA_ID, List.of(pdf), types, null, owner);

            // Assert
            ArgumentCaptor<VerificationMedia> cap = ArgumentCaptor.forClass(VerificationMedia.class);
            verify(verificationMediaRepository).save(cap.capture());
            assertThat(cap.getValue().getFileType()).isEqualTo(MediaType.PDF);
        }

        @Test
        @DisplayName("File ảnh (image/jpeg) → fileType = IMAGE")
        void uploadDocuments_imageMimeType_savesMediaTypeImage() {
            // Arrange
            MockMultipartFile img = new MockMultipartFile("files", "photo.jpg", "image/jpeg", "i".getBytes());
            List<String> types = List.of(CinemaDocumentType.FIRE_SAFETY_CERTIFICATE.name());

            stubCinemaFound();
            when(cinemaDocumentRepository.findByCinemaAndDocumentType(any(), any())).thenReturn(Optional.empty());
            when(cinemaDocumentRepository.save(any(CinemaDocument.class))).thenAnswer(inv -> {
                CinemaDocument d = inv.getArgument(0);
                d.setId(UUID.randomUUID());
                return d;
            });
            when(verificationMediaRepository.save(any(VerificationMedia.class))).thenAnswer(inv -> inv.getArgument(0));
            when(cloudinaryService.uploadFile(any(), anyString())).thenReturn("https://cdn/photo.jpg");

            // Act
            cinemaService.uploadDocuments(CINEMA_ID, List.of(img), types, null, owner);

            // Assert
            ArgumentCaptor<VerificationMedia> cap = ArgumentCaptor.forClass(VerificationMedia.class);
            verify(verificationMediaRepository).save(cap.capture());
            assertThat(cap.getValue().getFileType()).isEqualTo(MediaType.IMAGE);
        }

        @Test
        @DisplayName("File định dạng không được hỗ trợ → ERR_UNSUPPORTED_FILE_TYPE (400)")
        void uploadDocuments_unsupportedFileType_throwsBadRequest() {
            // Arrange
            MockMultipartFile xlsx = new MockMultipartFile("files", "data.xlsx",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "x".getBytes());
            List<String> types = List.of(CinemaDocumentType.BRANCH_BUSINESS_CERTIFICATE.name());

            stubCinemaFound();

            // Act & Assert
            assertThatThrownBy(() -> cinemaService.uploadDocuments(CINEMA_ID, List.of(xlsx), types, null, owner))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        assertThat(((AppException) ex).getCode()).isEqualTo("ERR_UNSUPPORTED_FILE_TYPE");
                        assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    });

            verify(cinemaDocumentRepository, never()).save(any());
            verify(verificationMediaRepository, never()).save(any());
        }

        @Test
        @DisplayName("documentType không hợp lệ → ERR_INVALID_DOCUMENT_TYPE (400)")
        void uploadDocuments_invalidDocumentType_throwsBadRequest() {
            // Arrange
            MockMultipartFile pdf = new MockMultipartFile("files", "doc.pdf", "application/pdf", "p".getBytes());
            List<String> types = List.of("INVALID_TYPE");

            stubCinemaFound();

            // Act & Assert
            assertThatThrownBy(() -> cinemaService.uploadDocuments(CINEMA_ID, List.of(pdf), types, null, owner))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        assertThat(((AppException) ex).getCode()).isEqualTo("ERR_INVALID_DOCUMENT_TYPE");
                        assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    });

            verify(cinemaDocumentRepository, never()).save(any());
            verify(verificationMediaRepository, never()).save(any());
        }

        @Test
        @DisplayName("files null → ERR_INVALID_UPLOAD_REQUEST (400), không truy cập DB")
        void uploadDocuments_nullFiles_throwsBadRequest() {
            assertThatThrownBy(() -> cinemaService.uploadDocuments(
                    CINEMA_ID, null, List.of(), null, owner))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        assertThat(((AppException) ex).getCode()).isEqualTo("ERR_INVALID_UPLOAD_REQUEST");
                        assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    });

            verify(cinemaRepository, never()).findById(any());
        }

        @Test
        @DisplayName("documentTypes null → ERR_INVALID_UPLOAD_REQUEST (400), không truy cập DB")
        void uploadDocuments_nullDocumentTypes_throwsBadRequest() {
            MockMultipartFile pdf = new MockMultipartFile("files", "cert.pdf", "application/pdf", "pdf".getBytes());

            assertThatThrownBy(() -> cinemaService.uploadDocuments(
                    CINEMA_ID, List.of(pdf), null, null, owner))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        assertThat(((AppException) ex).getCode()).isEqualTo("ERR_INVALID_UPLOAD_REQUEST");
                        assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    });

            verify(cinemaRepository, never()).findById(any());
        }

        @Test
        @DisplayName("files.size() != documentTypes.size() → ERR_FILES_TYPES_SIZE_MISMATCH (400), không truy cập DB")
        void uploadDocuments_sizeMismatch_throwsBadRequest() {
            MockMultipartFile pdf = new MockMultipartFile("files", "cert.pdf", "application/pdf", "pdf".getBytes());
            MockMultipartFile img = new MockMultipartFile("files", "photo.jpg", "image/jpeg", "img".getBytes());
            List<String> types = List.of(CinemaDocumentType.BRANCH_BUSINESS_CERTIFICATE.name()); // 1 type cho 2 files

            assertThatThrownBy(() -> cinemaService.uploadDocuments(
                    CINEMA_ID, List.of(pdf, img), types, null, owner))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        assertThat(((AppException) ex).getCode()).isEqualTo("ERR_FILES_TYPES_SIZE_MISMATCH");
                        assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    });

            verify(cinemaRepository, never()).findById(any());
        }

        @Test
        @DisplayName("Cinema không tồn tại → ERR_CINEMA_NOT_FOUND (404)")
        void uploadDocuments_cinemaNotFound_throwsNotFound() {
            when(cinemaRepository.findById(CINEMA_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cinemaService.uploadDocuments(
                    CINEMA_ID, List.of(), List.of(), null, owner))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        assertThat(((AppException) ex).getCode()).isEqualTo("ERR_CINEMA_NOT_FOUND");
                        assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    });
        }

        @Test
        @DisplayName("Không phải owner, không phải SUPER_ADMIN → ERR_CINEMA_FORBIDDEN (403)")
        void uploadDocuments_strangerUser_throwsForbidden() {
            when(cinemaRepository.findById(CINEMA_ID)).thenReturn(Optional.of(draftCinema));

            assertThatThrownBy(() -> cinemaService.uploadDocuments(
                    CINEMA_ID, List.of(), List.of(), null, stranger))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        assertThat(((AppException) ex).getCode()).isEqualTo("ERR_CINEMA_FORBIDDEN");
                        assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
                    });
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // submitCinema
    // ─────────────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("submitCinema")
    class SubmitCinemaTests {

        @Test
        @DisplayName("Owner submit cinema DRAFT → status = PENDING, submittedAt được set")
        void submitCinema_owner_draftCinema_becomePending() {
            // Arrange
            when(cinemaRepository.findById(CINEMA_ID)).thenReturn(Optional.of(draftCinema));
            when(cinemaRepository.save(any(Cinema.class))).thenAnswer(inv -> inv.getArgument(0));

            // Act
            CinemaResponse result = cinemaService.submitCinema(CINEMA_ID, owner);

            // Assert
            ArgumentCaptor<Cinema> captor = ArgumentCaptor.forClass(Cinema.class);
            verify(cinemaRepository).save(captor.capture());
            Cinema saved = captor.getValue();
            assertThat(saved.getStatus()).isEqualTo(CinemaStatus.PENDING);
            assertThat(saved.getSubmittedAt()).isNotNull();
            assertThat(result.status()).isEqualTo(CinemaStatus.PENDING);
        }

        @Test
        @DisplayName("SUPER_ADMIN submit cinema DRAFT → status = ACTIVE, submittedAt được set")
        void submitCinema_superAdmin_draftCinema_becomeActive() {
            // Arrange
            when(cinemaRepository.findById(CINEMA_ID)).thenReturn(Optional.of(draftCinema));
            when(cinemaRepository.save(any(Cinema.class))).thenAnswer(inv -> inv.getArgument(0));

            // Act
            CinemaResponse result = cinemaService.submitCinema(CINEMA_ID, superAdmin);

            // Assert
            ArgumentCaptor<Cinema> captor = ArgumentCaptor.forClass(Cinema.class);
            verify(cinemaRepository).save(captor.capture());
            Cinema saved = captor.getValue();
            assertThat(saved.getStatus()).isEqualTo(CinemaStatus.ACTIVE);
            assertThat(saved.getSubmittedAt()).isNotNull();
            assertThat(result.status()).isEqualTo(CinemaStatus.ACTIVE);
        }

        @Test
        @DisplayName("Cinema không ở DRAFT → ERR_CINEMA_NOT_DRAFT (400)")
        void submitCinema_notDraft_throwsBadRequest() {
            // Arrange — cinema đã PENDING
            Cinema pendingCinema = Cinema.builder()
                    .cinemaId(CINEMA_ID).brand(activeBrand).name("CGV HN")
                    .status(CinemaStatus.PENDING).isPrimary(false).build();

            when(cinemaRepository.findById(CINEMA_ID)).thenReturn(Optional.of(pendingCinema));

            // Act & Assert
            assertThatThrownBy(() -> cinemaService.submitCinema(CINEMA_ID, owner))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        assertThat(((AppException) ex).getCode()).isEqualTo("ERR_CINEMA_NOT_DRAFT");
                        assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    });

            verify(cinemaRepository, never()).save(any());
        }

        @Test
        @DisplayName("Cinema không tồn tại → ERR_CINEMA_NOT_FOUND (404)")
        void submitCinema_cinemaNotFound_throwsNotFound() {
            when(cinemaRepository.findById(CINEMA_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cinemaService.submitCinema(CINEMA_ID, owner))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        assertThat(((AppException) ex).getCode()).isEqualTo("ERR_CINEMA_NOT_FOUND");
                        assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    });
        }

        @Test
        @DisplayName("Không phải owner, không phải SUPER_ADMIN → ERR_CINEMA_FORBIDDEN (403)")
        void submitCinema_strangerUser_throwsForbidden() {
            when(cinemaRepository.findById(CINEMA_ID)).thenReturn(Optional.of(draftCinema));

            assertThatThrownBy(() -> cinemaService.submitCinema(CINEMA_ID, stranger))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        assertThat(((AppException) ex).getCode()).isEqualTo("ERR_CINEMA_FORBIDDEN");
                        assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
                    });

            verify(cinemaRepository, never()).save(any());
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // getCinemasByBrand
    // ─────────────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getCinemasByBrand")
    class GetCinemasByBrandTests {

        @Test
        @DisplayName("Owner, không có filter status → trả về tất cả rạp của brand")
        void getCinemasByBrand_ownerNoFilter_returnsAll() {
            Cinema c1 = Cinema.builder().cinemaId(UUID.randomUUID()).brand(activeBrand)
                    .name("CGV HN 1").address("HN").provinceName("Hà Nội")
                    .lat(BigDecimal.ONE).longitude(BigDecimal.ONE)
                    .status(CinemaStatus.ACTIVE).isPrimary(true).build();
            Cinema c2 = Cinema.builder().cinemaId(UUID.randomUUID()).brand(activeBrand)
                    .name("CGV HN 2").address("HN").provinceName("Hà Nội")
                    .lat(BigDecimal.ONE).longitude(BigDecimal.ONE)
                    .status(CinemaStatus.DRAFT).isPrimary(false).build();

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(activeBrand));
            when(cinemaRepository.findAllByBrand_BrandId(BRAND_ID)).thenReturn(List.of(c1, c2));

            List<CinemaResponse> result = cinemaService.getCinemasByBrand(BRAND_ID, null, owner);

            assertThat(result).hasSize(2);
            verify(cinemaRepository).findAllByBrand_BrandId(BRAND_ID);
            verify(cinemaRepository, never()).findAllByBrand_BrandIdAndStatus(any(), any());
        }

        @Test
        @DisplayName("Owner, filter status=ACTIVE → gọi findAllByBrand_BrandIdAndStatus")
        void getCinemasByBrand_ownerWithStatusFilter_returnsFiltered() {
            Cinema c1 = Cinema.builder().cinemaId(UUID.randomUUID()).brand(activeBrand)
                    .name("CGV HN 1").address("HN").provinceName("Hà Nội")
                    .lat(BigDecimal.ONE).longitude(BigDecimal.ONE)
                    .status(CinemaStatus.ACTIVE).isPrimary(true).build();

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(activeBrand));
            when(cinemaRepository.findAllByBrand_BrandIdAndStatus(BRAND_ID, CinemaStatus.ACTIVE))
                    .thenReturn(List.of(c1));

            List<CinemaResponse> result = cinemaService.getCinemasByBrand(BRAND_ID, CinemaStatus.ACTIVE, owner);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).status()).isEqualTo(CinemaStatus.ACTIVE);
            verify(cinemaRepository).findAllByBrand_BrandIdAndStatus(BRAND_ID, CinemaStatus.ACTIVE);
            verify(cinemaRepository, never()).findAllByBrand_BrandId(any());
        }

        @Test
        @DisplayName("BRAND_ADMIN có scope → được phép xem")
        void getCinemasByBrand_brandAdmin_allowed() {
            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(activeBrand));
            when(userRoleScopeRepository
                    .existsByUser_UserIdAndRole_RoleNameAndBrand_BrandId(ADMIN_ID, "BRAND_ADMIN", BRAND_ID))
                    .thenReturn(true);
            when(cinemaRepository.findAllByBrand_BrandId(BRAND_ID)).thenReturn(List.of());

            List<CinemaResponse> result = cinemaService.getCinemasByBrand(BRAND_ID, null, brandAdmin);

            assertThat(result).isEmpty();
        }

        @Test
        @DisplayName("SUPER_ADMIN → được phép xem bất kỳ brand")
        void getCinemasByBrand_superAdmin_allowed() {
            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(activeBrand));
            when(cinemaRepository.findAllByBrand_BrandId(BRAND_ID)).thenReturn(List.of());

            List<CinemaResponse> result = cinemaService.getCinemasByBrand(BRAND_ID, null, superAdmin);

            assertThat(result).isEmpty();
        }

        @Test
        @DisplayName("Brand không tồn tại → ERR_BRAND_NOT_FOUND (404)")
        void getCinemasByBrand_brandNotFound_throwsNotFound() {
            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cinemaService.getCinemasByBrand(BRAND_ID, null, owner))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        assertThat(((AppException) ex).getCode()).isEqualTo("ERR_BRAND_NOT_FOUND");
                        assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    });

            verify(cinemaRepository, never()).findAllByBrand_BrandId(any());
        }

        @Test
        @DisplayName("Không phải owner, không có scope, không phải SUPER_ADMIN → ERR_FORBIDDEN (403)")
        void getCinemasByBrand_stranger_throwsForbidden() {
            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(activeBrand));
            when(userRoleScopeRepository
                    .existsByUser_UserIdAndRole_RoleNameAndBrand_BrandId(STRANGER_ID, "BRAND_ADMIN", BRAND_ID))
                    .thenReturn(false);

            assertThatThrownBy(() -> cinemaService.getCinemasByBrand(BRAND_ID, null, stranger))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        assertThat(((AppException) ex).getCode()).isEqualTo("ERR_FORBIDDEN");
                        assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
                    });

            verify(cinemaRepository, never()).findAllByBrand_BrandId(any());
        }

        @Test
        @DisplayName("Response chứa isPrimary đúng theo entity")
        void getCinemasByBrand_responseIncludesIsPrimary() {
            Cinema primary = Cinema.builder().cinemaId(UUID.randomUUID()).brand(activeBrand)
                    .name("CGV Main").address("HN").provinceName("Hà Nội")
                    .lat(BigDecimal.ONE).longitude(BigDecimal.ONE)
                    .status(CinemaStatus.ACTIVE).isPrimary(true).build();

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(activeBrand));
            when(cinemaRepository.findAllByBrand_BrandId(BRAND_ID)).thenReturn(List.of(primary));

            List<CinemaResponse> result = cinemaService.getCinemasByBrand(BRAND_ID, null, owner);

            assertThat(result.get(0).isPrimary()).isTrue();
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // getCinemaById
    // ─────────────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getCinemaById")
    class GetCinemaByIdTests {

        @Test
        @DisplayName("Cinema ACTIVE → trả về CinemaResponse đúng fields")
        void getCinemaById_activeCinema_returnsResponse() {
            Cinema activeCinema = Cinema.builder()
                    .cinemaId(CINEMA_ID).brand(activeBrand).name("CGV Hà Nội")
                    .address("123 Tràng Tiền").provinceName("Hà Nội")
                    .lat(new BigDecimal("21.0285")).longitude(new BigDecimal("105.8542"))
                    .status(CinemaStatus.ACTIVE).isPrimary(true).build();

            when(cinemaRepository.findById(CINEMA_ID)).thenReturn(Optional.of(activeCinema));

            CinemaResponse result = cinemaService.getCinemaById(CINEMA_ID);

            assertThat(result.cinemaId()).isEqualTo(CINEMA_ID);
            assertThat(result.name()).isEqualTo("CGV Hà Nội");
            assertThat(result.status()).isEqualTo(CinemaStatus.ACTIVE);
            assertThat(result.isPrimary()).isTrue();
        }

        @Test
        @DisplayName("Cinema không tồn tại → ERR_CINEMA_NOT_FOUND (404)")
        void getCinemaById_notFound_throwsNotFound() {
            when(cinemaRepository.findById(CINEMA_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cinemaService.getCinemaById(CINEMA_ID))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        assertThat(((AppException) ex).getCode()).isEqualTo("ERR_CINEMA_NOT_FOUND");
                        assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    });
        }

        @Test
        @DisplayName("Cinema DRAFT → 404 (không lộ trạng thái nội bộ)")
        void getCinemaById_draftCinema_throwsNotFound() {
            when(cinemaRepository.findById(CINEMA_ID)).thenReturn(Optional.of(draftCinema));

            assertThatThrownBy(() -> cinemaService.getCinemaById(CINEMA_ID))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        assertThat(((AppException) ex).getCode()).isEqualTo("ERR_CINEMA_NOT_FOUND");
                        assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    });
        }

        @Test
        @DisplayName("Cinema PENDING → 404 (không lộ trạng thái nội bộ)")
        void getCinemaById_pendingCinema_throwsNotFound() {
            Cinema pendingCinema = Cinema.builder()
                    .cinemaId(CINEMA_ID).brand(activeBrand).name("CGV HN")
                    .address("HN").provinceName("Hà Nội")
                    .lat(BigDecimal.ONE).longitude(BigDecimal.ONE)
                    .status(CinemaStatus.PENDING).isPrimary(false).build();

            when(cinemaRepository.findById(CINEMA_ID)).thenReturn(Optional.of(pendingCinema));

            assertThatThrownBy(() -> cinemaService.getCinemaById(CINEMA_ID))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        assertThat(((AppException) ex).getCode()).isEqualTo("ERR_CINEMA_NOT_FOUND");
                        assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    });
        }
    }

    @Nested
    @DisplayName("getActiveCinemasByCoordinates")
    class GetActiveCinemasByCoordinatesTests {

        @Test
        @DisplayName("lat hoặc lng null → trả về mảng rỗng")
        void getActiveCinemasByCoordinates_nullCoordinates_returnsEmpty() {
            List<CinemaResponse> result1 = cinemaService.getActiveCinemasByCoordinates(null, 105.0);
            List<CinemaResponse> result2 = cinemaService.getActiveCinemasByCoordinates(21.0, null);
            List<CinemaResponse> result3 = cinemaService.getActiveCinemasByCoordinates(null, null);

            assertThat(result1).isEmpty();
            assertThat(result2).isEmpty();
            assertThat(result3).isEmpty();

            verifyNoInteractions(mapboxService, cinemaRepository);
        }

        @Test
        @DisplayName("lat, lng hợp lệ → lấy tên tỉnh từ mapbox và lọc rạp ACTIVE từ cache")
        void getActiveCinemasByCoordinates_validCoordinates_returnsActiveCinemasInProvince() {
            double lat = 21.0285;
            double lng = 105.8542;
            String province = "Hà Nội";

            Cinema cinema = Cinema.builder()
                    .cinemaId(CINEMA_ID).brand(activeBrand).name("CGV HN")
                    .address("HN").provinceName(province)
                    .lat(BigDecimal.valueOf(lat)).longitude(BigDecimal.valueOf(lng))
                    .status(CinemaStatus.ACTIVE).isPrimary(true).build();

            when(mapboxService.getProvinceNameFromCoordinates(lat, lng)).thenReturn(province);
            when(cinemaRepository.findAllByStatusWithBrand(CinemaStatus.ACTIVE))
                    .thenReturn(List.of(cinema));

            List<CinemaResponse> result = cinemaService.getActiveCinemasByCoordinates(lat, lng);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).cinemaId()).isEqualTo(CINEMA_ID);
            verify(mapboxService).getProvinceNameFromCoordinates(lat, lng);
            verify(cinemaRepository).findAllByStatusWithBrand(CinemaStatus.ACTIVE);
        }
    }
}
