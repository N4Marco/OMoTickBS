package com.n4marco.omotickbsserver.brand.service;

import com.n4marco.omotickbsserver.brand.dto.BrandResponse;
import com.n4marco.omotickbsserver.brand.dto.CheckNameResponse;
import com.n4marco.omotickbsserver.brand.dto.CreateBrandRequest;
import com.n4marco.omotickbsserver.brand.dto.DocumentUploadResponse;
import com.n4marco.omotickbsserver.brand.dto.UpdateBrandRequest;
import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandDocument;
import com.n4marco.omotickbsserver.brand.entity.BrandDocumentType;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;
import com.n4marco.omotickbsserver.brand.repository.BrandDocumentRepository;
import com.n4marco.omotickbsserver.brand.repository.BrandRepository;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BrandServiceTest {

    @Mock private BrandRepository brandRepository;
    @Mock private BrandDocumentRepository brandDocumentRepository;
    @Mock private VerificationMediaRepository verificationMediaRepository;
    @Mock private CloudinaryService cloudinaryService;

    @InjectMocks
    private BrandService brandService;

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
        @DisplayName("Tạo mới (brandId null) - không bị trùng brand ACTIVE -> trả về false")
        void checkName_newBrand_notTaken_returnsFalse() {
            when(brandRepository.existsByNameIgnoreCaseAndStatus("New Brand", BrandStatus.ACTIVE)).thenReturn(false);
            CheckNameResponse response = brandService.checkName("New Brand", null);
            assertThat(response.exists()).isFalse();
        }

        @Test
        @DisplayName("Tạo mới (brandId null) - trùng brand ACTIVE -> trả về true")
        void checkName_newBrand_taken_returnsTrue() {
            when(brandRepository.existsByNameIgnoreCaseAndStatus("Taken Brand", BrandStatus.ACTIVE)).thenReturn(true);
            CheckNameResponse response = brandService.checkName("Taken Brand", null);
            assertThat(response.exists()).isTrue();
        }

        @Test
        @DisplayName("Cập nhật (brand DRAFT) - không trùng brand ACTIVE khác -> trả về false")
        void checkName_updateDraftBrand_notTaken_returnsFalse() {
            Brand brand = Brand.builder().brandId(BRAND_ID).status(BrandStatus.DRAFT).build();
            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(brand));
            when(brandRepository.existsByNameIgnoreCaseAndStatusAndBrandIdNot("My Brand", BrandStatus.ACTIVE, BRAND_ID)).thenReturn(false);

            CheckNameResponse response = brandService.checkName("My Brand", BRAND_ID);
            assertThat(response.exists()).isFalse();
        }

        @Test
        @DisplayName("Cập nhật (brand ACTIVE) - trùng tên với brand khác -> trả về true")
        void checkName_updateActiveBrand_taken_returnsTrue() {
            Brand brand = Brand.builder().brandId(BRAND_ID).status(BrandStatus.ACTIVE).build();
            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(brand));
            when(brandRepository.existsByNameIgnoreCaseAndBrandIdNot("Other Active", BRAND_ID)).thenReturn(true);

            CheckNameResponse response = brandService.checkName("Other Active", BRAND_ID);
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
            CreateBrandRequest request = new CreateBrandRequest("CGV Việt Nam", "https://cdn/logo.png", "Chuỗi rạp lớn nhất");
            when(brandRepository.existsByNameIgnoreCaseAndStatus("CGV Việt Nam", BrandStatus.ACTIVE)).thenReturn(false);

            Brand saved = Brand.builder()
                    .brandId(BRAND_ID)
                    .name("CGV Việt Nam")
                    .logoUrl("https://cdn/logo.png")
                    .description("Chuỗi rạp lớn nhất")
                    .owner(memberUser)
                    .status(BrandStatus.DRAFT)
                    .build();
            when(brandRepository.save(any(Brand.class))).thenReturn(saved);

            BrandResponse response = brandService.createDraft(request, memberUser);

            assertThat(response.brandId()).isEqualTo(BRAND_ID);
            assertThat(response.status()).isEqualTo(BrandStatus.DRAFT);
            assertThat(response.description()).isEqualTo("Chuỗi rạp lớn nhất");

            ArgumentCaptor<Brand> captor = ArgumentCaptor.forClass(Brand.class);
            verify(brandRepository).save(captor.capture());
            assertThat(captor.getValue().getOwner()).isEqualTo(memberUser);
        }

        @Test
        @DisplayName("trùng tên với brand ACTIVE khác → ném ERR_BRAND_NAME_TAKEN (409 CONFLICT)")
        void createDraft_duplicateName_throwsConflict() {
            when(brandRepository.existsByNameIgnoreCaseAndStatus("CGV Việt Nam", BrandStatus.ACTIVE)).thenReturn(true);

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
    @DisplayName("uploadDocument")
    class UploadDocumentTests {

        private Brand draftBrand;

        @BeforeEach
        void setUpBrand() {
            draftBrand = Brand.builder()
                    .brandId(BRAND_ID)
                    .name("CGV")
                    .owner(memberUser)
                    .status(BrandStatus.DRAFT)
                    .documents(new ArrayList<>())
                    .build();
        }

        private BrandDocument existingDoc(String... fileUrls) {
            BrandDocument doc = BrandDocument.builder()
                    .id(UUID.randomUUID())
                    .brand(draftBrand)
                    .documentType(BrandDocumentType.FILM_SCREENING_LICENSE)
                    .mediaList(new ArrayList<>())
                    .build();
            for (String fileUrl : fileUrls) {
                doc.getMediaList().add(VerificationMedia.builder()
                        .brandDocument(doc)
                        .fileUrl(fileUrl)
                        .fileType(com.n4marco.omotickbsserver.shared.entity.MediaType.PDF)
                        .build());
            }
            return doc;
        }

        @Test
        @DisplayName("upload 2 file PDF cho ĐKDN → tạo BrandDocument + VerificationMedia thành công")
        void uploadDocument_multiplePdf_success() {
            MockMultipartFile file1 = new MockMultipartFile(
                    "files", "1.pdf", "application/pdf", new byte[]{1, 2, 3});
            MockMultipartFile file2 = new MockMultipartFile(
                    "files", "2.pdf", "application/pdf", new byte[]{4, 5, 6});

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(draftBrand));
            when(brandDocumentRepository.findByBrandAndDocumentType(draftBrand, BrandDocumentType.BUSINESS_REGISTRATION_CERTIFICATE))
                    .thenReturn(Optional.empty());
            when(cloudinaryService.uploadFile(any(), eq("brands/documents"))).thenReturn("https://cdn/doc.pdf");

            UUID docId = UUID.randomUUID();
            BrandDocument savedDoc = BrandDocument.builder()
                    .id(docId)
                    .brand(draftBrand)
                    .documentType(BrandDocumentType.BUSINESS_REGISTRATION_CERTIFICATE)
                    .build();
            when(brandDocumentRepository.save(any(BrandDocument.class))).thenReturn(savedDoc);
            when(verificationMediaRepository.save(any(VerificationMedia.class))).thenAnswer(i -> i.getArgument(0));

            DocumentUploadResponse response = brandService.uploadDocument(
                    BRAND_ID,
                    "BUSINESS_REGISTRATION_CERTIFICATE",
                    List.of(file1, file2),
                    List.of(),
                    "note test",
                    memberUser);

            assertThat(response.documentIds()).containsExactly(docId);
            verify(verificationMediaRepository, times(2)).save(any(VerificationMedia.class));
        }

        @Test
        @DisplayName("sửa note không upload file mới → giữ nguyên file cũ")
        void uploadDocument_noteOnly_keepsExistingFiles() {
            BrandDocument doc = existingDoc("https://cdn/old.pdf");

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(draftBrand));
            when(brandDocumentRepository.findByBrandAndDocumentType(draftBrand, BrandDocumentType.FILM_SCREENING_LICENSE))
                    .thenReturn(Optional.of(doc));
            when(brandDocumentRepository.save(any(BrandDocument.class))).thenAnswer(i -> i.getArgument(0));

            DocumentUploadResponse response = brandService.uploadDocument(
                    BRAND_ID,
                    "FILM_SCREENING_LICENSE",
                    List.of(),
                    List.of("https://cdn/old.pdf"),
                    "note mới",
                    memberUser);

            assertThat(response.documentIds()).containsExactly(doc.getId());
            assertThat(doc.getDocumentNote()).isEqualTo("note mới");
            assertThat(doc.getMediaList()).extracting(VerificationMedia::getFileUrl)
                    .containsExactly("https://cdn/old.pdf");
            verify(cloudinaryService, never()).uploadFile(any(), any());
        }

        @Test
        @DisplayName("xóa note → documentNote được set null")
        void uploadDocument_blankNote_clearsNote() {
            BrandDocument doc = existingDoc("https://cdn/old.pdf");
            doc.setDocumentNote("note cũ");

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(draftBrand));
            when(brandDocumentRepository.findByBrandAndDocumentType(draftBrand, BrandDocumentType.FILM_SCREENING_LICENSE))
                    .thenReturn(Optional.of(doc));
            when(brandDocumentRepository.save(any(BrandDocument.class))).thenAnswer(i -> i.getArgument(0));

            brandService.uploadDocument(
                    BRAND_ID,
                    "FILM_SCREENING_LICENSE",
                    List.of(),
                    List.of("https://cdn/old.pdf"),
                    "",
                    memberUser);

            assertThat(doc.getDocumentNote()).isNull();
            assertThat(doc.getMediaList()).hasSize(1);
        }

        @Test
        @DisplayName("xóa một file trong document type → chỉ giữ file được gửi trong existingFileUrls")
        void uploadDocument_removeOneExistingFile_keepsRequestedUrls() {
            BrandDocument doc = existingDoc("https://cdn/front.pdf", "https://cdn/back.pdf");
            doc.setDocumentType(BrandDocumentType.BUSINESS_REGISTRATION_CERTIFICATE);

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(draftBrand));
            when(brandDocumentRepository.findByBrandAndDocumentType(draftBrand, BrandDocumentType.BUSINESS_REGISTRATION_CERTIFICATE))
                    .thenReturn(Optional.of(doc));
            when(brandDocumentRepository.save(any(BrandDocument.class))).thenAnswer(i -> i.getArgument(0));

            brandService.uploadDocument(
                    BRAND_ID,
                    "BUSINESS_REGISTRATION_CERTIFICATE",
                    List.of(),
                    List.of("https://cdn/back.pdf"),
                    null,
                    memberUser);

            assertThat(doc.getMediaList()).extracting(VerificationMedia::getFileUrl)
                    .containsExactly("https://cdn/back.pdf");
        }

        @Test
        @DisplayName("replace file → xóa media cũ và upload media mới")
        void uploadDocument_replaceFile_uploadsNewFileOnly() {
            BrandDocument doc = existingDoc("https://cdn/old.pdf");
            MockMultipartFile newFile = new MockMultipartFile(
                    "files", "new.pdf", "application/pdf", new byte[]{9});

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(draftBrand));
            when(brandDocumentRepository.findByBrandAndDocumentType(draftBrand, BrandDocumentType.FILM_SCREENING_LICENSE))
                    .thenReturn(Optional.of(doc));
            when(cloudinaryService.uploadFile(newFile, "brands/documents")).thenReturn("https://cdn/new.pdf");
            when(brandDocumentRepository.save(any(BrandDocument.class))).thenAnswer(i -> i.getArgument(0));
            when(verificationMediaRepository.save(any(VerificationMedia.class))).thenAnswer(i -> i.getArgument(0));

            brandService.uploadDocument(
                    BRAND_ID,
                    "FILM_SCREENING_LICENSE",
                    List.of(newFile),
                    List.of(),
                    null,
                    memberUser);

            assertThat(doc.getMediaList()).extracting(VerificationMedia::getFileUrl)
                    .containsExactly("https://cdn/new.pdf");
            verify(cloudinaryService).uploadFile(newFile, "brands/documents");
        }

        @Test
        @DisplayName("xóa toàn bộ file của document type → xóa BrandDocument")
        void uploadDocument_removeAllFiles_deletesDocument() {
            BrandDocument doc = existingDoc("https://cdn/old.pdf");
            draftBrand.getDocuments().add(doc);

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(draftBrand));
            when(brandDocumentRepository.findByBrandAndDocumentType(draftBrand, BrandDocumentType.FILM_SCREENING_LICENSE))
                    .thenReturn(Optional.of(doc));

            DocumentUploadResponse response = brandService.uploadDocument(
                    BRAND_ID,
                    "FILM_SCREENING_LICENSE",
                    List.of(),
                    List.of(),
                    "",
                    memberUser);

            assertThat(response.documentIds()).isEmpty();
            assertThat(draftBrand.getDocuments()).doesNotContain(doc);
            verify(brandDocumentRepository).delete(doc);
            verify(brandDocumentRepository).flush();
        }

        @Test
        @DisplayName("existingFileUrls không thuộc document hiện tại → ném ERR_INVALID_EXISTING_FILE")
        void uploadDocument_foreignExistingFileUrl_throwsBadRequest() {
            BrandDocument doc = existingDoc("https://cdn/old.pdf");

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(draftBrand));
            when(brandDocumentRepository.findByBrandAndDocumentType(draftBrand, BrandDocumentType.FILM_SCREENING_LICENSE))
                    .thenReturn(Optional.of(doc));

            assertThatThrownBy(() ->
                    brandService.uploadDocument(
                            BRAND_ID,
                            "FILM_SCREENING_LICENSE",
                            List.of(),
                            List.of("https://cdn/other.pdf"),
                            null,
                            memberUser))
                    .isInstanceOf(AppException.class)
                    .hasFieldOrPropertyWithValue("code", "ERR_INVALID_EXISTING_FILE");
        }

        @Test
        @DisplayName("vượt quá số lượng file cho phép → ném ERR_FILE_LIMIT (400)")
        void uploadDocument_exceedsFileLimit_throwsBadRequest() {
            MockMultipartFile file1 = new MockMultipartFile("files", "1.pdf", "application/pdf", new byte[]{1});
            MockMultipartFile file2 = new MockMultipartFile("files", "2.pdf", "application/pdf", new byte[]{2});

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(draftBrand));

            // FILM_SCREENING_LICENSE chỉ cho phép 1 file
            assertThatThrownBy(() ->
                    brandService.uploadDocument(
                            BRAND_ID,
                            "FILM_SCREENING_LICENSE",
                            List.of(file1, file2),
                            List.of(),
                            null,
                            memberUser))
                    .isInstanceOf(AppException.class)
                    .hasFieldOrPropertyWithValue("code", "ERR_FILE_LIMIT");
        }

        @Test
        @DisplayName("user không phải owner → ném ERR_BRAND_FORBIDDEN (403)")
        void uploadDocument_notOwner_throwsForbidden() {
            User otherUser = User.builder()
                    .userId(UUID.randomUUID())
                    .email("other@test.com")
                    .passwordHash("hashed")
                    .isActive(true)
                    .build();
            otherUser.setRoleScopes(List.of());

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(draftBrand));

            assertThatThrownBy(() ->
                    brandService.uploadDocument(
                            BRAND_ID,
                            "BUSINESS_REGISTRATION_CERTIFICATE",
                            List.of(new MockMultipartFile("files", "f.pdf", "application/pdf", new byte[]{1})),
                            List.of(),
                            null,
                            otherUser))
                    .isInstanceOf(AppException.class)
                    .hasFieldOrPropertyWithValue("code", "ERR_BRAND_FORBIDDEN");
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

            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(brand));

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

            when(brandRepository.findByIdWithOwnerAndDocuments(BRAND_ID)).thenReturn(Optional.of(brand));

            BrandResponse response = brandService.getBrandById(BRAND_ID, superAdminUser);

            assertThat(response.brandId()).isEqualTo(BRAND_ID);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // updateBrand
    // ─────────────────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("updateBrand")
    class UpdateBrandTests {

        private Brand draftBrand;
        private Brand activeBrand;

        @BeforeEach
        void setUpBrand() {
            draftBrand = Brand.builder()
                    .brandId(BRAND_ID)
                    .name("CGV Việt Nam")
                    .logoUrl("https://cdn/old-logo.png")
                    .description("Mô tả cũ")
                    .owner(memberUser)
                    .status(BrandStatus.DRAFT)
                    .build();

            activeBrand = Brand.builder()
                    .brandId(BRAND_ID)
                    .name("Lotte")
                    .owner(memberUser)
                    .status(BrandStatus.ACTIVE)
                    .build();
        }

        @Test
        @DisplayName("cập nhật tên DRAFT brand (không trùng ACTIVE) -> thành công")
        void updateBrand_draftBrand_notTaken_success() {
            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(draftBrand));
            when(brandRepository.existsByNameIgnoreCaseAndStatusAndBrandIdNot("Lotte Cinema", BrandStatus.ACTIVE, BRAND_ID)).thenReturn(false);
            when(brandRepository.save(any(Brand.class))).thenAnswer(i -> i.getArgument(0));

            UpdateBrandRequest request = new UpdateBrandRequest("Lotte Cinema", "Mô tả mới", false);
            BrandResponse response = brandService.updateBrand(BRAND_ID, request, null, memberUser);

            assertThat(response.name()).isEqualTo("Lotte Cinema");
            assertThat(response.description()).isEqualTo("Mô tả mới");
        }

        @Test
        @DisplayName("cập nhật tên DRAFT brand (trùng ACTIVE) -> báo lỗi 409")
        void updateBrand_draftBrand_taken_throwsConflict() {
            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(draftBrand));
            when(brandRepository.existsByNameIgnoreCaseAndStatusAndBrandIdNot("Lotte", BrandStatus.ACTIVE, BRAND_ID)).thenReturn(true);

            UpdateBrandRequest request = new UpdateBrandRequest("Lotte", "Mô tả mới", false);

            assertThatThrownBy(() -> brandService.updateBrand(BRAND_ID, request, null, memberUser))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getCode()).isEqualTo("ERR_BRAND_NAME_TAKEN"));
            verify(brandRepository, never()).save(any());
        }

        @Test
        @DisplayName("cập nhật tên ACTIVE brand (trùng tên brand khác bất kỳ) -> báo lỗi 409")
        void updateBrand_activeBrand_taken_throwsConflict() {
            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(activeBrand));
            when(brandRepository.existsByNameIgnoreCaseAndBrandIdNot("Beta", BRAND_ID)).thenReturn(true);

            UpdateBrandRequest request = new UpdateBrandRequest("Beta", null, false);

            assertThatThrownBy(() -> brandService.updateBrand(BRAND_ID, request, null, memberUser))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getCode()).isEqualTo("ERR_BRAND_NAME_TAKEN"));
        }

        @Test
        @DisplayName("upload logo mới qua multipart — Cloudinary được gọi, logoUrl được cập nhật")
        void updateBrand_withLogoFile_uploadsToCloudinary() {
            MockMultipartFile logo = new MockMultipartFile("logo", "logo.png", "image/png", new byte[]{1, 2, 3});

            when(brandRepository.findById(BRAND_ID)).thenReturn(Optional.of(draftBrand));
            when(cloudinaryService.uploadFile(logo, "brands/logos")).thenReturn("https://cdn/new-logo.png");
            when(brandRepository.save(any(Brand.class))).thenAnswer(i -> i.getArgument(0));

            BrandResponse response = brandService.updateBrand(BRAND_ID, new UpdateBrandRequest(null, null, false), logo, memberUser);

            assertThat(response.logoUrl()).isEqualTo("https://cdn/new-logo.png");
            verify(cloudinaryService).uploadFile(logo, "brands/logos");
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // getMyBrands
    // ─────────────────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("getMyBrands")
    class GetMyBrandsTests {

        @Test
        @DisplayName("lấy danh sách brand (không lọc status) → gọi findMyBrandsWithPagination")
        void getMyBrands_noStatusFilter_callsCorrectRepositoryMethod() {
            Brand brand = Brand.builder()
                    .brandId(BRAND_ID)
                    .name("CGV")
                    .owner(memberUser)
                    .status(BrandStatus.ACTIVE)
                    .build();

            org.springframework.data.domain.Page<Brand> pageResult = new org.springframework.data.domain.PageImpl<>(List.of(brand));
            when(brandRepository.findMyBrandsWithPagination(eq(memberUser), any())).thenReturn(pageResult);

            var result = brandService.getMyBrands(memberUser, null, 0, 10);

            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getContent().get(0).brandId()).isEqualTo(BRAND_ID);
            verify(brandRepository).findMyBrandsWithPagination(eq(memberUser), any());
        }

        @Test
        @DisplayName("lấy danh sách brand (có lọc status) → gọi findMyBrandsByStatusWithPagination")
        void getMyBrands_withStatusFilter_callsCorrectRepositoryMethod() {
            Brand brand = Brand.builder()
                    .brandId(BRAND_ID)
                    .name("CGV")
                    .owner(memberUser)
                    .status(BrandStatus.DRAFT)
                    .build();

            org.springframework.data.domain.Page<Brand> pageResult = new org.springframework.data.domain.PageImpl<>(List.of(brand));
            when(brandRepository.findMyBrandsByStatusWithPagination(eq(memberUser), eq(BrandStatus.DRAFT), any())).thenReturn(pageResult);

            var result = brandService.getMyBrands(memberUser, BrandStatus.DRAFT, 0, 10);

            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getContent().get(0).status()).isEqualTo(BrandStatus.DRAFT);
            verify(brandRepository).findMyBrandsByStatusWithPagination(eq(memberUser), eq(BrandStatus.DRAFT), any());
        }
    }
}
