package com.n4marco.omotickbsserver.brand.service;

import com.n4marco.omotickbsserver.brand.dto.BrandResponse;
import com.n4marco.omotickbsserver.brand.dto.CreateBrandRequest;
import com.n4marco.omotickbsserver.brand.dto.DocumentUploadResponse;
import com.n4marco.omotickbsserver.brand.dto.UpdateBrandRequest;
import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandDocument;
import com.n4marco.omotickbsserver.brand.entity.BrandDocumentType;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;
import com.n4marco.omotickbsserver.brand.repository.BrandDocumentRepository;
import com.n4marco.omotickbsserver.brand.repository.BrandRepository;
import com.n4marco.omotickbsserver.shared.entity.MediaType;
import com.n4marco.omotickbsserver.shared.entity.VerificationMedia;
import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.repository.VerificationMediaRepository;
import com.n4marco.omotickbsserver.upload.service.CloudinaryService;
import com.n4marco.omotickbsserver.user.entity.Role;
import com.n4marco.omotickbsserver.user.entity.User;
import com.n4marco.omotickbsserver.user.entity.UserRoleScope;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Unit tests cho BrandService — createDraft, uploadDocuments, submitBrand.
 * Mockito thuần, không cần Spring context hay DB thật.
 */
@ExtendWith(MockitoExtension.class)
class BrandServiceTest {

    @Mock private BrandRepository brandRepository;
    @Mock private BrandDocumentRepository brandDocumentRepository;
    @Mock private VerificationMediaRepository verificationMediaRepository;
    @Mock private CloudinaryService cloudinaryService;

    @InjectMocks
    private BrandService brandService;

    // ─── Fixtures ─────────────────────────────────────────────────────────────

    private static final UUID BRAND_ID = UUID.randomUUID();
    private static final UUID USER_ID  = UUID.randomUUID();

    private User memberUser;
    private User superAdminUser;

    @BeforeEach
    void setUp() {
        Role memberRole = new Role();
        memberRole.setRoleName("MEMBER");
        memberRole.setPermissions(Set.of());

        UserRoleScope memberScope = new UserRoleScope();
        memberScope.setRole(memberRole);

        memberUser = User.builder()
                .userId(USER_ID)
                .email("partner@test.com")
                .fullName("Test Partner")
                .passwordHash("hashed")
                .isActive(true)
                .build();
        memberUser.setRoleScopes(List.of(memberScope));

        Role adminRole = new Role();
        adminRole.setRoleName("SUPER_ADMIN");
        adminRole.setPermissions(Set.of());

        UserRoleScope adminScope = new UserRoleScope();
        adminScope.setRole(adminRole);

        superAdminUser = User.builder()
                .userId(UUID.randomUUID())
                .email("admin@test.com")
                .fullName("Super Admin")
                .passwordHash("hashed")
                .isActive(true)
                .build();
        superAdminUser.setRoleScopes(List.of(adminScope));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // checkName
    // ─────────────────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("checkName")
    class CheckNameTests {

        @Test
        @DisplayName("tên chưa tồn tại (hoặc chỉ tồn tại của mình) → trả về exists=false")
        void checkName_notTaken_returnsFalse() {
            when(brandRepository.existsByNameIgnoreCaseAndOwner_UserIdNot("New Brand", USER_ID)).thenReturn(false);

            var response = brandService.checkName("New Brand", memberUser);

            assertThat(response.exists()).isFalse();
        }

        @Test
        @DisplayName("tên đã bị người khác dùng → trả về exists=true")
        void checkName_takenByOther_returnsTrue() {
            when(brandRepository.existsByNameIgnoreCaseAndOwner_UserIdNot("Taken Brand", USER_ID)).thenReturn(true);

            var response = brandService.checkName("Taken Brand", memberUser);

            assertThat(response.exists()).isTrue();
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // createDraft
    // ─────────────────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("createDraft")
    class CreateDraftTests {

        @Test
        @DisplayName("tạo brand DRAFT thành công, owner = người gọi API")
        void createDraft_success() {
            // Arrange
            CreateBrandRequest request = new CreateBrandRequest("CGV Việt Nam", "https://cdn/logo.png", "Chuỗi rạp lớn nhất");
            when(brandRepository.existsByNameIgnoreCaseAndOwner_UserIdNot("CGV Việt Nam", USER_ID)).thenReturn(false);

            Brand saved = Brand.builder()
                    .brandId(BRAND_ID)
                    .name("CGV Việt Nam")
                    .logoUrl("https://cdn/logo.png")
                    .description("Chuỗi rạp lớn nhất")
                    .owner(memberUser)
                    .status(BrandStatus.DRAFT)
                    .build();
            when(brandRepository.save(any(Brand.class))).thenReturn(saved);

            // Act
            BrandResponse response = brandService.createDraft(request, memberUser);

            // Assert
            assertThat(response.brandId()).isEqualTo(BRAND_ID);
            assertThat(response.status()).isEqualTo(BrandStatus.DRAFT);
            assertThat(response.description()).isEqualTo("Chuỗi rạp lớn nhất");

            ArgumentCaptor<Brand> captor = ArgumentCaptor.forClass(Brand.class);
            verify(brandRepository).save(captor.capture());
            assertThat(captor.getValue().getOwner()).isEqualTo(memberUser);
        }

        @Test
        @DisplayName("trùng tên với brand của người khác → ném ERR_BRAND_NAME_TAKEN (409 CONFLICT)")
        void createDraft_duplicateName_throwsConflict() {
            when(brandRepository.existsByNameIgnoreCaseAndOwner_UserIdNot("CGV Việt Nam", USER_ID)).thenReturn(true);

            assertThatThrownBy(() ->
                    brandService.createDraft(new CreateBrandRequest("CGV Việt Nam", null, null), memberUser))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        AppException appEx = (AppException) ex;
                        assertThat(appEx.getCode()).isEqualTo("ERR_BRAND_NAME_TAKEN");
                        assertThat(appEx.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    });

            verify(brandRepository, never()).save(any());
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // uploadDocuments
    // ─────────────────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("uploadDocuments")
    class UploadDocumentsTests {

        private Brand draftBrand;

        @BeforeEach
        void setUpBrand() {
            draftBrand = Brand.builder()
                    .brandId(BRAND_ID)
                    .name("CGV")
                    .owner(memberUser)
                    .status(BrandStatus.DRAFT)
                    .build();
        }

        @Test
        @DisplayName("upload 1 file PDF → tạo BrandDocument + VerificationMedia thành công")
        void uploadDocuments_singlePdf_success() {
            MockMultipartFile file = new MockMultipartFile(
                    "files", "gcndkdn.pdf", "application/pdf", new byte[]{1, 2, 3});

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(draftBrand));
            when(brandDocumentRepository.findByBrandAndDocumentType(draftBrand, BrandDocumentType.BUSINESS_REGISTRATION_CERTIFICATE))
                    .thenReturn(Optional.empty());
            when(cloudinaryService.uploadFile(file, "brands/documents")).thenReturn("https://cdn/gcndkdn.pdf");

            UUID docId = UUID.randomUUID();
            BrandDocument savedDoc = BrandDocument.builder()
                    .id(docId)
                    .brand(draftBrand)
                    .documentType(BrandDocumentType.BUSINESS_REGISTRATION_CERTIFICATE)
                    .build();
            when(brandDocumentRepository.save(any(BrandDocument.class))).thenReturn(savedDoc);
            when(verificationMediaRepository.save(any(VerificationMedia.class))).thenAnswer(i -> i.getArgument(0));

            // Act
            DocumentUploadResponse response = brandService.uploadDocuments(
                    BRAND_ID,
                    List.of(file),
                    List.of("BUSINESS_REGISTRATION_CERTIFICATE"),
                    null,
                    memberUser);

            // Assert
            assertThat(response.documentIds()).containsExactly(docId);

            ArgumentCaptor<VerificationMedia> mediaCaptor = ArgumentCaptor.forClass(VerificationMedia.class);
            verify(verificationMediaRepository).save(mediaCaptor.capture());
            assertThat(mediaCaptor.getValue().getFileType()).isEqualTo(MediaType.PDF);
            assertThat(mediaCaptor.getValue().getFileUrl()).isEqualTo("https://cdn/gcndkdn.pdf");
        }

        @Test
        @DisplayName("upload 2 file cùng documentType (2 mặt) → 1 BrandDocument duy nhất, 2 VerificationMedia")
        void uploadDocuments_twoFilesOneDocType_singleDocTwoMedias() {
            MockMultipartFile front = new MockMultipartFile("files", "mat-truoc.png", "image/png", new byte[]{1});
            MockMultipartFile back  = new MockMultipartFile("files", "mat-sau.png",  "image/png", new byte[]{2});

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(draftBrand));

            UUID docId = UUID.randomUUID();
            BrandDocument sharedDoc = BrandDocument.builder()
                    .id(docId)
                    .brand(draftBrand)
                    .documentType(BrandDocumentType.BUSINESS_REGISTRATION_CERTIFICATE)
                    .build();

            // Lần đầu chưa có → empty; lần sau cache đã có nên không gọi thêm
            when(brandDocumentRepository.findByBrandAndDocumentType(draftBrand, BrandDocumentType.BUSINESS_REGISTRATION_CERTIFICATE))
                    .thenReturn(Optional.empty());
            when(brandDocumentRepository.save(any(BrandDocument.class))).thenReturn(sharedDoc);
            when(cloudinaryService.uploadFile(any(), anyString()))
                    .thenReturn("https://cdn/front.png", "https://cdn/back.png");
            when(verificationMediaRepository.save(any(VerificationMedia.class))).thenAnswer(i -> i.getArgument(0));

            // Act
            DocumentUploadResponse response = brandService.uploadDocuments(
                    BRAND_ID,
                    List.of(front, back),
                    List.of("BUSINESS_REGISTRATION_CERTIFICATE", "BUSINESS_REGISTRATION_CERTIFICATE"),
                    null,
                    memberUser);

            // Assert — chỉ 1 documentId được trả về (cùng doc)
            assertThat(response.documentIds()).hasSize(1).containsExactly(docId);

            // repository.save gọi ≤ 2 lần (có thể 1 nếu cache hoạt động đúng)
            verify(brandDocumentRepository, atMostOnce()).findByBrandAndDocumentType(any(), any());
            // 2 VerificationMedia được tạo
            verify(verificationMediaRepository, times(2)).save(any(VerificationMedia.class));
        }

        @Test
        @DisplayName("note được ghi vào BrandDocument dựa trên documentType key")
        void uploadDocuments_withNote_setsDocumentNote() {
            MockMultipartFile file = new MockMultipartFile("files", "logo.jpg", "image/jpeg", new byte[]{1});

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(draftBrand));
            when(brandDocumentRepository.findByBrandAndDocumentType(any(), any())).thenReturn(Optional.empty());
            when(cloudinaryService.uploadFile(any(), anyString())).thenReturn("https://cdn/logo.jpg");

            ArgumentCaptor<BrandDocument> docCaptor = ArgumentCaptor.forClass(BrandDocument.class);
            BrandDocument savedDoc = BrandDocument.builder()
                    .id(UUID.randomUUID())
                    .brand(draftBrand)
                    .documentType(BrandDocumentType.TRADEMARK_CERTIFICATE)
                    .build();
            when(brandDocumentRepository.save(any())).thenReturn(savedDoc);
            when(verificationMediaRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            // Act
            brandService.uploadDocuments(
                    BRAND_ID,
                    List.of(file),
                    List.of("TRADEMARK_CERTIFICATE"),
                    Map.of("TRADEMARK_CERTIFICATE", "Bản sao có công chứng"),
                    memberUser);

            // Assert
            verify(brandDocumentRepository).save(docCaptor.capture());
            assertThat(docCaptor.getValue().getDocumentNote()).isEqualTo("Bản sao có công chứng");
        }

        @Test
        @DisplayName("file video → ném ERR_UNSUPPORTED_FILE_TYPE (400 BAD REQUEST)")
        void uploadDocuments_videoFile_throwsUnsupportedType() {
            MockMultipartFile video = new MockMultipartFile("files", "clip.mp4", "video/mp4", new byte[]{1});

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(draftBrand));

            assertThatThrownBy(() ->
                    brandService.uploadDocuments(
                            BRAND_ID,
                            List.of(video),
                            List.of("BUSINESS_REGISTRATION_CERTIFICATE"),
                            null,
                            memberUser))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        AppException appEx = (AppException) ex;
                        assertThat(appEx.getCode()).isEqualTo("ERR_UNSUPPORTED_FILE_TYPE");
                        assertThat(appEx.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    });

            verify(cloudinaryService, never()).uploadFile(any(), anyString());
        }

        @Test
        @DisplayName("định dạng không xác định và không có đuôi file hợp lệ → ném ERR_UNSUPPORTED_FILE_TYPE")
        void uploadDocuments_unknownContentType_throwsUnsupportedType() {
            MockMultipartFile file = new MockMultipartFile("files", "document.docx", "application/octet-stream", new byte[]{1});

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(draftBrand));

            assertThatThrownBy(() ->
                    brandService.uploadDocuments(
                            BRAND_ID,
                            List.of(file),
                            List.of("BUSINESS_REGISTRATION_CERTIFICATE"),
                            null,
                            memberUser))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getCode()).isEqualTo("ERR_UNSUPPORTED_FILE_TYPE"));
        }

        @Test
        @DisplayName("documentType không hợp lệ → ném ERR_INVALID_DOCUMENT_TYPE")
        void uploadDocuments_invalidDocumentType_throwsError() {
            MockMultipartFile file = new MockMultipartFile("files", "file.pdf", "application/pdf", new byte[]{1});

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(draftBrand));

            assertThatThrownBy(() ->
                    brandService.uploadDocuments(
                            BRAND_ID,
                            List.of(file),
                            List.of("INVALID_TYPE"),
                            null,
                            memberUser))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getCode()).isEqualTo("ERR_INVALID_DOCUMENT_TYPE"));
        }

        @Test
        @DisplayName("user không phải owner và không phải SUPER_ADMIN → ném ERR_BRAND_FORBIDDEN (403)")
        void uploadDocuments_notOwner_throwsForbidden() {
            // Brand thuộc về memberUser, nhưng otherUser cố upload
            User otherUser = User.builder()
                    .userId(UUID.randomUUID())
                    .email("other@test.com")
                    .passwordHash("hashed")
                    .isActive(true)
                    .build();
            otherUser.setRoleScopes(List.of());

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(draftBrand));

            assertThatThrownBy(() ->
                    brandService.uploadDocuments(
                            BRAND_ID,
                            List.of(new MockMultipartFile("files", "f.pdf", "application/pdf", new byte[]{1})),
                            List.of("BUSINESS_REGISTRATION_CERTIFICATE"),
                            null,
                            otherUser))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        AppException appEx = (AppException) ex;
                        assertThat(appEx.getCode()).isEqualTo("ERR_BRAND_FORBIDDEN");
                        assertThat(appEx.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
                    });
        }

        @Test
        @DisplayName("brand không tồn tại → ném ERR_BRAND_NOT_FOUND (404)")
        void uploadDocuments_brandNotFound_throwsNotFound() {
            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() ->
                    brandService.uploadDocuments(
                            BRAND_ID,
                            List.of(new MockMultipartFile("files", "f.pdf", "application/pdf", new byte[]{1})),
                            List.of("BUSINESS_REGISTRATION_CERTIFICATE"),
                            null,
                            memberUser))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getCode()).isEqualTo("ERR_BRAND_NOT_FOUND"));
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // submitBrand
    // ─────────────────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("submitBrand")
    class SubmitBrandTests {

        @Test
        @DisplayName("owner submit DRAFT → chuyển sang PENDING")
        void submitBrand_ownerSubmit_becomesPending() {
            Brand draftBrand = Brand.builder()
                    .brandId(BRAND_ID)
                    .name("CGV")
                    .owner(memberUser)
                    .status(BrandStatus.DRAFT)
                    .build();

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(draftBrand));
            when(brandRepository.save(any(Brand.class))).thenAnswer(i -> i.getArgument(0));

            BrandResponse response = brandService.submitBrand(BRAND_ID, memberUser);

            assertThat(response.status()).isEqualTo(BrandStatus.PENDING);
        }

        @Test
        @DisplayName("SUPER_ADMIN submit DRAFT → tự động chuyển sang ACTIVE")
        void submitBrand_superAdminSubmit_becomesActive() {
            Brand draftBrand = Brand.builder()
                    .brandId(BRAND_ID)
                    .name("CGV")
                    .owner(superAdminUser)
                    .status(BrandStatus.DRAFT)
                    .build();

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(draftBrand));
            when(brandRepository.save(any(Brand.class))).thenAnswer(i -> i.getArgument(0));

            BrandResponse response = brandService.submitBrand(BRAND_ID, superAdminUser);

            assertThat(response.status()).isEqualTo(BrandStatus.ACTIVE);
        }

        @Test
        @DisplayName("submit brand không ở DRAFT → ném ERR_BRAND_NOT_DRAFT (400)")
        void submitBrand_alreadyPending_throwsBadRequest() {
            Brand pendingBrand = Brand.builder()
                    .brandId(BRAND_ID)
                    .name("CGV")
                    .owner(memberUser)
                    .status(BrandStatus.PENDING)
                    .build();

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(pendingBrand));

            assertThatThrownBy(() -> brandService.submitBrand(BRAND_ID, memberUser))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        AppException appEx = (AppException) ex;
                        assertThat(appEx.getCode()).isEqualTo("ERR_BRAND_NOT_DRAFT");
                        assertThat(appEx.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    });

            verify(brandRepository, never()).save(any());
        }

        @Test
        @DisplayName("user không phải owner → ném ERR_BRAND_FORBIDDEN (403)")
        void submitBrand_notOwner_throwsForbidden() {
            User stranger = User.builder()
                    .userId(UUID.randomUUID())
                    .email("stranger@test.com")
                    .passwordHash("hashed")
                    .isActive(true)
                    .build();
            stranger.setRoleScopes(List.of());

            Brand draftBrand = Brand.builder()
                    .brandId(BRAND_ID)
                    .name("CGV")
                    .owner(memberUser)
                    .status(BrandStatus.DRAFT)
                    .build();

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(draftBrand));

            assertThatThrownBy(() -> brandService.submitBrand(BRAND_ID, stranger))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getCode()).isEqualTo("ERR_BRAND_FORBIDDEN"));
        }

        @Test
        @DisplayName("brand không tồn tại → ném ERR_BRAND_NOT_FOUND (404)")
        void submitBrand_brandNotFound_throwsNotFound() {
            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> brandService.submitBrand(BRAND_ID, memberUser))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getCode()).isEqualTo("ERR_BRAND_NOT_FOUND"));
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // getBrandById
    // ─────────────────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("getBrandById")
    class GetBrandByIdTests {

        @Test
        @DisplayName("owner lấy brand thành công → trả về BrandResponse đúng")
        void getBrandById_owner_returnsResponse() {
            Brand brand = Brand.builder()
                    .brandId(BRAND_ID)
                    .name("CGV")
                    .logoUrl("https://cdn/logo.png")
                    .description("Mô tả")
                    .owner(memberUser)
                    .status(BrandStatus.ACTIVE)
                    .build();

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(brand));

            BrandResponse response = brandService.getBrandById(BRAND_ID, memberUser);

            assertThat(response.brandId()).isEqualTo(BRAND_ID);
            assertThat(response.name()).isEqualTo("CGV");
            assertThat(response.status()).isEqualTo(BrandStatus.ACTIVE);
        }

        @Test
        @DisplayName("SUPER_ADMIN lấy brand không phải của mình → thành công")
        void getBrandById_superAdmin_returnsResponse() {
            Brand brand = Brand.builder()
                    .brandId(BRAND_ID)
                    .name("CGV")
                    .owner(memberUser)
                    .status(BrandStatus.PENDING)
                    .build();

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(brand));

            BrandResponse response = brandService.getBrandById(BRAND_ID, superAdminUser);

            assertThat(response.brandId()).isEqualTo(BRAND_ID);
        }

        @Test
        @DisplayName("user không phải owner → ném ERR_BRAND_FORBIDDEN (403)")
        void getBrandById_notOwner_throwsForbidden() {
            User stranger = User.builder()
                    .userId(UUID.randomUUID())
                    .email("stranger@test.com")
                    .passwordHash("hashed")
                    .isActive(true)
                    .build();
            stranger.setRoleScopes(List.of());

            Brand brand = Brand.builder()
                    .brandId(BRAND_ID)
                    .name("CGV")
                    .owner(memberUser)
                    .status(BrandStatus.ACTIVE)
                    .build();

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(brand));

            assertThatThrownBy(() -> brandService.getBrandById(BRAND_ID, stranger))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getCode()).isEqualTo("ERR_BRAND_FORBIDDEN"));
        }

        @Test
        @DisplayName("brand không tồn tại → ném ERR_BRAND_NOT_FOUND (404)")
        void getBrandById_brandNotFound_throwsNotFound() {
            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> brandService.getBrandById(BRAND_ID, memberUser))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getCode()).isEqualTo("ERR_BRAND_NOT_FOUND"));
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // updateBrand
    // ─────────────────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("updateBrand")
    class UpdateBrandTests {

        private Brand activeBrand;

        @BeforeEach
        void setUpBrand() {
            activeBrand = Brand.builder()
                    .brandId(BRAND_ID)
                    .name("CGV Việt Nam")
                    .logoUrl("https://cdn/old-logo.png")
                    .description("Mô tả cũ")
                    .owner(memberUser)
                    .status(BrandStatus.ACTIVE)
                    .build();
        }

        @Test
        @DisplayName("cập nhật tên và description thành công (không gửi logo)")
        void updateBrand_allFields_success() {
            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(activeBrand));
            when(brandRepository.existsByNameIgnoreCaseAndBrandIdNot("Lotte Cinema", BRAND_ID)).thenReturn(false);
            when(brandRepository.save(any(Brand.class))).thenAnswer(i -> i.getArgument(0));

            UpdateBrandRequest request = new UpdateBrandRequest("Lotte Cinema", "Mô tả mới");
            BrandResponse response = brandService.updateBrand(BRAND_ID, request, null, memberUser);

            assertThat(response.name()).isEqualTo("Lotte Cinema");
            assertThat(response.logoUrl()).isEqualTo("https://cdn/old-logo.png"); // giữ logo cũ
            assertThat(response.description()).isEqualTo("Mô tả mới");
        }

        @Test
        @DisplayName("upload logo mới qua multipart — Cloudinary được gọi, logoUrl được cập nhật")
        void updateBrand_withLogoFile_uploadsToCloudinary() {
            MockMultipartFile logo = new MockMultipartFile("logo", "logo.png", "image/png", new byte[]{1, 2, 3});

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(activeBrand));
            when(cloudinaryService.uploadFile(logo, "brands/logos")).thenReturn("https://cdn/new-logo.png");
            when(brandRepository.save(any(Brand.class))).thenAnswer(i -> i.getArgument(0));

            BrandResponse response = brandService.updateBrand(BRAND_ID, new UpdateBrandRequest(null, null), logo, memberUser);

            assertThat(response.logoUrl()).isEqualTo("https://cdn/new-logo.png");
            verify(cloudinaryService).uploadFile(logo, "brands/logos");
        }

        @Test
        @DisplayName("chỉ cập nhật description (partial update) — name và logoUrl không thay đổi")
        void updateBrand_onlyDescription_otherFieldsUnchanged() {
            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(activeBrand));
            when(brandRepository.save(any(Brand.class))).thenAnswer(i -> i.getArgument(0));

            UpdateBrandRequest request = new UpdateBrandRequest(null, "Mô tả mới");
            BrandResponse response = brandService.updateBrand(BRAND_ID, request, null, memberUser);

            assertThat(response.name()).isEqualTo("CGV Việt Nam");
            assertThat(response.logoUrl()).isEqualTo("https://cdn/old-logo.png");
            assertThat(response.description()).isEqualTo("Mô tả mới");
            verify(brandRepository, never()).existsByNameIgnoreCaseAndBrandIdNot(anyString(), any());
            verify(cloudinaryService, never()).uploadFile(any(), anyString());
        }

        @Test
        @DisplayName("đổi tên → tên mới bị trùng với brand khác → ném ERR_BRAND_NAME_TAKEN (409)")
        void updateBrand_duplicateName_throwsConflict() {
            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(activeBrand));
            when(brandRepository.existsByNameIgnoreCaseAndBrandIdNot("Lotte Cinema", BRAND_ID)).thenReturn(true);

            UpdateBrandRequest request = new UpdateBrandRequest("Lotte Cinema", null);

            assertThatThrownBy(() -> brandService.updateBrand(BRAND_ID, request, null, memberUser))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> {
                        AppException appEx = (AppException) ex;
                        assertThat(appEx.getCode()).isEqualTo("ERR_BRAND_NAME_TAKEN");
                        assertThat(appEx.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    });

            verify(brandRepository, never()).save(any());
        }

        @Test
        @DisplayName("user không phải owner → ném ERR_BRAND_FORBIDDEN (403)")
        void updateBrand_notOwner_throwsForbidden() {
            User stranger = User.builder()
                    .userId(UUID.randomUUID())
                    .email("stranger@test.com")
                    .passwordHash("hashed")
                    .isActive(true)
                    .build();
            stranger.setRoleScopes(List.of());

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(activeBrand));

            assertThatThrownBy(() ->
                    brandService.updateBrand(BRAND_ID, new UpdateBrandRequest(null, "desc"), null, stranger))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getCode()).isEqualTo("ERR_BRAND_FORBIDDEN"));
        }

        @Test
        @DisplayName("brand không tồn tại → ném ERR_BRAND_NOT_FOUND (404)")
        void updateBrand_brandNotFound_throwsNotFound() {
            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() ->
                    brandService.updateBrand(BRAND_ID, new UpdateBrandRequest("X", null), null, memberUser))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getCode()).isEqualTo("ERR_BRAND_NOT_FOUND"));
        }
    }
}
