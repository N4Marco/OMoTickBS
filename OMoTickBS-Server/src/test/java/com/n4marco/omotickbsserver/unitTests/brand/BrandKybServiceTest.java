package com.n4marco.omotickbsserver.unitTests.brand;

import com.n4marco.omotickbsserver.brand.dto.*;
import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandDocument;
import com.n4marco.omotickbsserver.brand.entity.BrandDocumentType;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;
import com.n4marco.omotickbsserver.brand.repository.BrandDocumentRepository;
import com.n4marco.omotickbsserver.brand.repository.BrandRepository;
import com.n4marco.omotickbsserver.brand.service.BrandKybService;
import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocument;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;
import com.n4marco.omotickbsserver.cinema.repository.CinemaDocumentRepository;
import com.n4marco.omotickbsserver.cinema.repository.CinemaRepository;
import com.n4marco.omotickbsserver.shared.entity.MediaType;
import com.n4marco.omotickbsserver.shared.entity.VerificationMedia;
import com.n4marco.omotickbsserver.shared.entity.VerificationStatus;
import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.exception.ErrorCode;
import com.n4marco.omotickbsserver.shared.repository.VerificationMediaRepository;
import com.n4marco.omotickbsserver.shared.service.StorageService;
import com.n4marco.omotickbsserver.user.entity.User;
import com.n4marco.omotickbsserver.user.repository.UserRoleScopeRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class BrandKybServiceTest {

    @Mock private BrandRepository brandRepository;
    @Mock private BrandDocumentRepository brandDocumentRepository;
    @Mock private CinemaRepository cinemaRepository;
    @Mock private CinemaDocumentRepository cinemaDocumentRepository;
    @Mock private VerificationMediaRepository verificationMediaRepository;
    @Mock private UserRoleScopeRepository userRoleScopeRepository;
    @Mock private StorageService storageService;
    @InjectMocks private BrandKybService brandKybService;

    private User buildUser(UUID id, String email) {
        return User.builder()
                .id(id)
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
    @DisplayName("checkName")
    class CheckNameTests {

        @Test
        @DisplayName("brandId null và tên brand đã tồn tại ở trạng thái ACTIVE trả về true")
        void checkName_newBrandNameExists_shouldReturnTrue() {
            when(brandRepository.existsByNameIgnoreCaseAndStatus("Brand A", BrandStatus.ACTIVE)).thenReturn(true);
            CheckNameResponse response = brandKybService.checkName("Brand A", null);
            assertThat(response.exists()).isTrue();
        }

        @Test
        @DisplayName("brandId null và tên brand chưa tồn tại ở trạng thái ACTIVE trả về false")
        void checkName_newBrandNameUnique_shouldReturnFalse() {
            when(brandRepository.existsByNameIgnoreCaseAndStatus("Brand A", BrandStatus.ACTIVE)).thenReturn(false);
            CheckNameResponse response = brandKybService.checkName("Brand A", null);
            assertThat(response.exists()).isFalse();
        }

        @Test
        @DisplayName("brandId khác null, trạng thái khác ACTIVE và tên trùng với brand khác đang PENDING hoặc ACTIVE trả về true")
        void checkName_draftBrandNameConflict_shouldReturnTrue() {
            UUID brandId = UUID.randomUUID();
            Brand brand = buildBrand(brandId, "Brand A", BrandStatus.DRAFT, null);
            when(brandRepository.findById(brandId)).thenReturn(Optional.of(brand));
            when(brandRepository.existsByNameIgnoreCaseAndStatusInAndIdNot(
                    "Brand B", List.of(BrandStatus.PENDING, BrandStatus.ACTIVE), brandId))
                    .thenReturn(true);

            CheckNameResponse response = brandKybService.checkName("Brand B", brandId);
            assertThat(response.exists()).isTrue();
        }

        @Test
        @DisplayName("brandId khác null, trạng thái ACTIVE và tên trùng với brand khác trả về true")
        void checkName_activeBrandNameConflict_shouldReturnTrue() {
            UUID brandId = UUID.randomUUID();
            Brand brand = buildBrand(brandId, "Brand A", BrandStatus.ACTIVE, null);
            when(brandRepository.findById(brandId)).thenReturn(Optional.of(brand));
            when(brandRepository.existsByNameIgnoreCaseAndIdNot("Brand B", brandId)).thenReturn(true);

            CheckNameResponse response = brandKybService.checkName("Brand B", brandId);
            assertThat(response.exists()).isTrue();
        }

        @Test
        @DisplayName("tên brand không trùng với bất kỳ brand nào khác trả về false")
        void checkName_uniqueName_shouldReturnFalse() {
            UUID brandId = UUID.randomUUID();
            Brand brand = buildBrand(brandId, "Brand A", BrandStatus.DRAFT, null);
            when(brandRepository.findById(brandId)).thenReturn(Optional.of(brand));
            when(brandRepository.existsByNameIgnoreCaseAndStatusInAndIdNot(
                    "Brand B", List.of(BrandStatus.PENDING, BrandStatus.ACTIVE), brandId))
                    .thenReturn(false);

            CheckNameResponse response = brandKybService.checkName("Brand B", brandId);
            assertThat(response.exists()).isFalse();
        }
    }

    @Nested
    @DisplayName("createInfoDraft")
    class CreateInfoDraftTests {

        @Test
        @DisplayName("thông tin hợp lệ tạo thành công bản nháp brand và tải lên logo")
        void createInfoDraft_validRequest_shouldCreateDraft() {
            User user = buildUser(UUID.randomUUID(), "owner@example.com");
            MultipartFile logoFile = mock(MultipartFile.class);
            BrandKybCreateRequest request = new BrandKybCreateRequest("Brand A", "Desc", "123456", logoFile);

            when(userRoleScopeRepository.existsByUserAndBrandIsNotNull(user)).thenReturn(false);
            when(brandRepository.existsByOwner(user)).thenReturn(false);
            when(brandRepository.existsByNameIgnoreCaseAndStatusIn(anyString(), anyList())).thenReturn(false);
            when(storageService.uploadFile(any(), anyString())).thenReturn("http://logo.url");
            when(brandRepository.save(any(Brand.class))).thenAnswer(i -> i.getArgument(0));

            BrandKybCreateResponse response = brandKybService.createInfoDraft(request, user);

            assertThat(response).isNotNull();
            assertThat(response.name()).isEqualTo("Brand A");
            assertThat(response.logoUrl()).isEqualTo("http://logo.url");
        }

        @Test
        @DisplayName("user đã thuộc một scope brand khác ném AppException CONFLICT")
        void createInfoDraft_userHasBrandScope_shouldThrowConflict() {
            User user = buildUser(UUID.randomUUID(), "owner@example.com");
            BrandKybCreateRequest request = new BrandKybCreateRequest("Brand A", "Desc", "123456", null);

            when(userRoleScopeRepository.existsByUserAndBrandIsNotNull(user)).thenReturn(true);

            assertThatThrownBy(() -> brandKybService.createInfoDraft(request, user))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.CONFLICT));
        }

        @Test
        @DisplayName("user đã sở hữu một brand khác ném AppException CONFLICT")
        void createInfoDraft_userOwnsBrand_shouldThrowConflict() {
            User user = buildUser(UUID.randomUUID(), "owner@example.com");
            BrandKybCreateRequest request = new BrandKybCreateRequest("Brand A", "Desc", "123456", null);

            when(userRoleScopeRepository.existsByUserAndBrandIsNotNull(user)).thenReturn(false);
            when(brandRepository.existsByOwner(user)).thenReturn(true);

            assertThatThrownBy(() -> brandKybService.createInfoDraft(request, user))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.CONFLICT));
        }

        @Test
        @DisplayName("tên brand đã tồn tại ở trạng thái PENDING hoặc ACTIVE ném AppException CONFLICT")
        void createInfoDraft_brandNameConflict_shouldThrowConflict() {
            User user = buildUser(UUID.randomUUID(), "owner@example.com");
            BrandKybCreateRequest request = new BrandKybCreateRequest("Brand A", "Desc", "123456", null);

            when(userRoleScopeRepository.existsByUserAndBrandIsNotNull(user)).thenReturn(false);
            when(brandRepository.existsByOwner(user)).thenReturn(false);
            when(brandRepository.existsByNameIgnoreCaseAndStatusIn("Brand A", List.of(BrandStatus.PENDING, BrandStatus.ACTIVE))).thenReturn(true);

            assertThatThrownBy(() -> brandKybService.createInfoDraft(request, user))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.CONFLICT));
        }
    }

    @Nested
    @DisplayName("updateInfoDraft")
    class UpdateInfoDraftTests {

        @Test
        @DisplayName("thông tin hợp lệ cập nhật thành công bản nháp khi user là owner")
        void updateInfoDraft_validDraftUpdate_shouldUpdateSuccessfully() {
            UUID id = UUID.randomUUID();
            User user = buildUser(id, "owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.DRAFT, user);
            BrandKybUpdateRequest request = new BrandKybUpdateRequest("Brand B", "New Desc", "654321", false, null);

            when(brandRepository.findById(brand.getId())).thenReturn(Optional.of(brand));
            when(brandRepository.existsByNameIgnoreCaseAndStatusInAndIdNot(anyString(), anyList(), any())).thenReturn(false);
            when(brandRepository.save(any(Brand.class))).thenAnswer(i -> i.getArgument(0));

            BrandKybUpdateResponse response = brandKybService.updateInfoDraft(brand.getId(), request, user);

            assertThat(response).isNotNull();
            assertThat(response.name()).isEqualTo("Brand B");
            assertThat(response.description()).isEqualTo("New Desc");
        }

        @Test
        @DisplayName("thông tin hợp lệ cập nhật thành công brand khi trạng thái là ACTIVE")
        void updateInfoDraft_validActiveUpdate_shouldUpdateSuccessfully() {
            UUID id = UUID.randomUUID();
            User user = buildUser(id, "owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.ACTIVE, user);
            BrandKybUpdateRequest request = new BrandKybUpdateRequest("Brand B", "New Desc", "654321", false, null);

            when(brandRepository.findById(brand.getId())).thenReturn(Optional.of(brand));
            when(brandRepository.existsByNameIgnoreCaseAndIdNot(anyString(), any())).thenReturn(false);
            when(brandRepository.save(any(Brand.class))).thenAnswer(i -> i.getArgument(0));

            BrandKybUpdateResponse response = brandKybService.updateInfoDraft(brand.getId(), request, user);

            assertThat(response).isNotNull();
            assertThat(response.name()).isEqualTo("Brand B");
        }

        @Test
        @DisplayName("không tìm thấy brand ném AppException NOT_FOUND")
        void updateInfoDraft_brandNotFound_shouldThrowNotFound() {
            UUID brandId = UUID.randomUUID();
            User user = buildUser(UUID.randomUUID(), "owner@example.com");
            BrandKybUpdateRequest request = new BrandKybUpdateRequest("Brand B", "Desc", "123", false, null);

            when(brandRepository.findById(brandId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> brandKybService.updateInfoDraft(brandId, request, user))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND));
        }

        @Test
        @DisplayName("brand đang nháp và user không phải owner ném AppException FORBIDDEN")
        void updateInfoDraft_userNotOwnerOfDraft_shouldThrowForbidden() {
            User owner = buildUser(UUID.randomUUID(), "owner@example.com");
            User other = buildUser(UUID.randomUUID(), "other@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.DRAFT, owner);
            BrandKybUpdateRequest request = new BrandKybUpdateRequest("Brand B", "Desc", "123", false, null);

            when(brandRepository.findById(brand.getId())).thenReturn(Optional.of(brand));

            assertThatThrownBy(() -> brandKybService.updateInfoDraft(brand.getId(), request, other))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN));
        }

        @Test
        @DisplayName("brand đang chờ duyệt ném AppException INVALID_STATE")
        void updateInfoDraft_brandIsPending_shouldThrowInvalidState() {
            User owner = buildUser(UUID.randomUUID(), "owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.PENDING, owner);
            BrandKybUpdateRequest request = new BrandKybUpdateRequest("Brand B", "Desc", "123", false, null);

            when(brandRepository.findById(brand.getId())).thenReturn(Optional.of(brand));

            assertThatThrownBy(() -> brandKybService.updateInfoDraft(brand.getId(), request, owner))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.INVALID_STATE));
        }

        @Test
        @DisplayName("tên brand cập nhật bị trống ném AppException VALIDATION")
        void updateInfoDraft_nameIsBlank_shouldThrowValidation() {
            UUID id = UUID.randomUUID();
            User user = buildUser(id, "owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.DRAFT, user);
            BrandKybUpdateRequest request = new BrandKybUpdateRequest("", "Desc", "123", false, null);

            when(brandRepository.findById(brand.getId())).thenReturn(Optional.of(brand));

            assertThatThrownBy(() -> brandKybService.updateInfoDraft(brand.getId(), request, user))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.VALIDATION));
        }

        @Test
        @DisplayName("tên cập nhật trùng với brand khác (đối với Draft) ném AppException CONFLICT")
        void updateInfoDraft_draftNameConflict_shouldThrowConflict() {
            UUID id = UUID.randomUUID();
            User user = buildUser(id, "owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.DRAFT, user);
            BrandKybUpdateRequest request = new BrandKybUpdateRequest("Brand B", "Desc", "123", false, null);

            when(brandRepository.findById(brand.getId())).thenReturn(Optional.of(brand));
            when(brandRepository.existsByNameIgnoreCaseAndStatusInAndIdNot("Brand B", List.of(BrandStatus.PENDING, BrandStatus.ACTIVE), brand.getId()))
                    .thenReturn(true);

            assertThatThrownBy(() -> brandKybService.updateInfoDraft(brand.getId(), request, user))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.CONFLICT));
        }

        @Test
        @DisplayName("tên cập nhật trùng với brand khác (đối với Active) ném AppException CONFLICT")
        void updateInfoDraft_activeNameConflict_shouldThrowConflict() {
            UUID id = UUID.randomUUID();
            User user = buildUser(id, "owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.ACTIVE, user);
            BrandKybUpdateRequest request = new BrandKybUpdateRequest("Brand B", "Desc", "123", false, null);

            when(brandRepository.findById(brand.getId())).thenReturn(Optional.of(brand));
            when(brandRepository.existsByNameIgnoreCaseAndIdNot("Brand B", brand.getId()))
                    .thenReturn(true);

            assertThatThrownBy(() -> brandKybService.updateInfoDraft(brand.getId(), request, user))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.CONFLICT));
        }

        @Test
        @DisplayName("cập nhật logo mới thành công khi có truyền file logo")
        void updateInfoDraft_logoFileProvided_shouldUploadLogo() {
            UUID id = UUID.randomUUID();
            User user = buildUser(id, "owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.DRAFT, user);
            MultipartFile file = mock(MultipartFile.class);
            when(file.isEmpty()).thenReturn(false);
            BrandKybUpdateRequest request = new BrandKybUpdateRequest(null, null, null, false, file);

            when(brandRepository.findById(brand.getId())).thenReturn(Optional.of(brand));
            when(storageService.uploadFile(file, StorageService.BRAND_LOGOS_FOLDER)).thenReturn("http://newlogo.url");
            when(brandRepository.save(any(Brand.class))).thenAnswer(i -> i.getArgument(0));

            BrandKybUpdateResponse response = brandKybService.updateInfoDraft(brand.getId(), request, user);

            assertThat(response.logoUrl()).isEqualTo("http://newlogo.url");
        }

        @Test
        @DisplayName("xóa logo thành công khi removeLogo là true và không truyền file")
        void updateInfoDraft_removeLogo_shouldSetLogoUrlToNull() {
            UUID id = UUID.randomUUID();
            User user = buildUser(id, "owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.DRAFT, user);
            brand.setLogoUrl("http://logo.url");
            BrandKybUpdateRequest request = new BrandKybUpdateRequest(null, null, null, true, null);

            when(brandRepository.findById(brand.getId())).thenReturn(Optional.of(brand));
            when(brandRepository.save(any(Brand.class))).thenAnswer(i -> i.getArgument(0));

            BrandKybUpdateResponse response = brandKybService.updateInfoDraft(brand.getId(), request, user);

            assertThat(response.logoUrl()).isNull();
        }
    }

    @Nested
    @DisplayName("uploadDocumentsDraft")
    class UploadDocumentsDraftTests {

        @Test
        @DisplayName("tải tài liệu và lưu file thành công khi brand nháp và user là owner")
        void uploadDocumentsDraft_validRequest_shouldUploadSuccessfully() {
            UUID id = UUID.randomUUID();
            User user = buildUser(id, "owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.DRAFT, user);
            MultipartFile file = mock(MultipartFile.class);
            when(file.isEmpty()).thenReturn(false);
            when(file.getContentType()).thenReturn("image/png");

            when(brandRepository.findById(brand.getId())).thenReturn(Optional.of(brand));
            when(brandDocumentRepository.existsByBrandAndDocumentType(brand, BrandDocumentType.BUSINESS_REGISTRATION_CERTIFICATE)).thenReturn(false);
            when(storageService.uploadFile(any(), anyString())).thenReturn("http://file.url");
            when(brandDocumentRepository.save(any(BrandDocument.class))).thenAnswer(i -> i.getArgument(0));

            BrandDocKybUploadResponse response = brandKybService.uploadDocumentsDraft(
                    brand.getId(), "BUSINESS_REGISTRATION_CERTIFICATE", new BrandDocKybRequest(null, null, null, null, "note", List.of(file), null, null), user);

            assertThat(response).isNotNull();
            verify(brandDocumentRepository, times(2)).save(argThat(d -> d.getVerificationStatus() == VerificationStatus.DRAFT));
            verify(verificationMediaRepository).save(any(VerificationMedia.class));
        }

        @Test
        @DisplayName("không tìm thấy brand ném AppException NOT_FOUND")
        void uploadDocumentsDraft_brandNotFound_shouldThrowNotFound() {
            UUID brandId = UUID.randomUUID();
            User user = buildUser(UUID.randomUUID(), "owner@example.com");

            when(brandRepository.findById(brandId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> brandKybService.uploadDocumentsDraft(brandId, "BUSINESS_REGISTRATION_CERTIFICATE", new BrandDocKybRequest(null, null, null, null, "note", List.of(), null, null), user))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND));
        }

        @Test
        @DisplayName("brand đang nháp và user không phải owner ném AppException FORBIDDEN")
        void uploadDocumentsDraft_notOwner_shouldThrowForbidden() {
            User owner = buildUser(UUID.randomUUID(), "owner@example.com");
            User other = buildUser(UUID.randomUUID(), "other@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.DRAFT, owner);

            when(brandRepository.findById(brand.getId())).thenReturn(Optional.of(brand));

            assertThatThrownBy(() -> brandKybService.uploadDocumentsDraft(brand.getId(), "BUSINESS_REGISTRATION_CERTIFICATE", new BrandDocKybRequest(null, null, null, null, "note", List.of(), null, null), other))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN));
        }

        @Test
        @DisplayName("loại tài liệu đã tồn tại cho brand ném AppException CONFLICT")
        void uploadDocumentsDraft_docTypeAlreadyExists_shouldThrowConflict() {
            UUID id = UUID.randomUUID();
            User user = buildUser(id, "owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.DRAFT, user);

            when(brandRepository.findById(brand.getId())).thenReturn(Optional.of(brand));
            when(brandDocumentRepository.existsByBrandAndDocumentType(brand, BrandDocumentType.BUSINESS_REGISTRATION_CERTIFICATE)).thenReturn(true);

            assertThatThrownBy(() -> brandKybService.uploadDocumentsDraft(brand.getId(), "BUSINESS_REGISTRATION_CERTIFICATE", new BrandDocKybRequest(null, null, null, null, "note", List.of(), null, null), user))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.CONFLICT));
        }

        @Test
        @DisplayName("số lượng file tải lên vượt quá giới hạn ném AppException FILE_LIMIT")
        void uploadDocumentsDraft_exceedFileLimit_shouldThrowFileLimit() {
            UUID id = UUID.randomUUID();
            User user = buildUser(id, "owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.DRAFT, user);
            MultipartFile f1 = mock(MultipartFile.class);
            MultipartFile f2 = mock(MultipartFile.class);
            MultipartFile f3 = mock(MultipartFile.class);

            when(brandRepository.findById(brand.getId())).thenReturn(Optional.of(brand));
            when(brandDocumentRepository.existsByBrandAndDocumentType(brand, BrandDocumentType.BUSINESS_REGISTRATION_CERTIFICATE)).thenReturn(false);

            assertThatThrownBy(() -> brandKybService.uploadDocumentsDraft(brand.getId(), "BUSINESS_REGISTRATION_CERTIFICATE", new BrandDocKybRequest(null, null, null, null, "note", List.of(f1, f2, f3), null, null), user))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.FILE_LIMIT));
        }
    }

    @Nested
    @DisplayName("updateDocumentDraft")
    class UpdateDocumentDraftTests {

        @Test
        @DisplayName("cập nhật tài liệu thành công (giữ lại, xóa và thêm file mới)")
        void updateDocumentDraft_validRequest_shouldUpdateSuccessfully() {
            UUID id = UUID.randomUUID();
            User user = buildUser(id, "owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.DRAFT, user);

            UUID mId1 = UUID.randomUUID();
            UUID mId2 = UUID.randomUUID();
            VerificationMedia media1 = VerificationMedia.builder().id(mId1).fileUrl("url1").build();
            VerificationMedia media2 = VerificationMedia.builder().id(mId2).fileUrl("url2").build();
            BrandDocument doc = BrandDocument.builder()
                    .brand(brand)
                    .documentType(BrandDocumentType.BUSINESS_REGISTRATION_CERTIFICATE)
                    .mediaList(new ArrayList<>(List.of(media1, media2)))
                    .build();

            MultipartFile file = mock(MultipartFile.class);
            when(file.isEmpty()).thenReturn(false);
            when(file.getContentType()).thenReturn("image/png");

            when(brandRepository.findById(brand.getId())).thenReturn(Optional.of(brand));
            when(brandDocumentRepository.findByBrandAndDocumentType(brand, BrandDocumentType.BUSINESS_REGISTRATION_CERTIFICATE))
                    .thenReturn(Optional.of(doc));
            when(storageService.uploadFile(file, StorageService.BRAND_DOCS_FOLDER)).thenReturn("url3");
            when(brandDocumentRepository.save(doc)).thenReturn(doc);

            BrandDocKybUpdateResponse response = brandKybService.updateDocumentDraft(
                    brand.getId(), "BUSINESS_REGISTRATION_CERTIFICATE", new BrandDocKybRequest(null, null, null, null, "new note", List.of(file), List.of(mId1), List.of(mId2)), user);

            assertThat(response).isNotNull();
            assertThat(response.documentNote()).isEqualTo("new note");
            verify(storageService).deleteFile("url2");
            verify(verificationMediaRepository).save(any(VerificationMedia.class));
            verify(brandDocumentRepository).save(argThat(d -> "new note".equals(d.getDocumentNote())));
        }

        @Test
        @DisplayName("xóa tài liệu và file đi kèm thành công khi không còn file nào được giữ lại")
        void updateDocumentDraft_noFilesRemaining_shouldDeleteDocument() {
            UUID id = UUID.randomUUID();
            User user = buildUser(id, "owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.DRAFT, user);

            UUID mId1 = UUID.randomUUID();
            VerificationMedia media1 = VerificationMedia.builder().id(mId1).fileUrl("url1").build();
            BrandDocument doc = BrandDocument.builder()
                    .brand(brand)
                    .documentType(BrandDocumentType.BUSINESS_REGISTRATION_CERTIFICATE)
                    .mediaList(new ArrayList<>(List.of(media1)))
                    .build();
            brand.getDocuments().add(doc);

            when(brandRepository.findById(brand.getId())).thenReturn(Optional.of(brand));
            when(brandDocumentRepository.findByBrandAndDocumentType(brand, BrandDocumentType.BUSINESS_REGISTRATION_CERTIFICATE))
                    .thenReturn(Optional.of(doc));

            BrandDocKybUpdateResponse response = brandKybService.updateDocumentDraft(
                    brand.getId(), "BUSINESS_REGISTRATION_CERTIFICATE", new BrandDocKybRequest(null, null, null, null, "new note", List.of(), List.of(), List.of(mId1)), user);

            assertThat(response).isNull();
            assertThat(brand.getDocuments()).doesNotContain(doc);
            verify(storageService).deleteFile("url1");
            verify(brandDocumentRepository).delete(doc);
        }

        @Test
        @DisplayName("không tìm thấy brand hoặc tài liệu ném AppException NOT_FOUND")
        void updateDocumentDraft_notFound_shouldThrowNotFound() {
            UUID brandId = UUID.randomUUID();
            User user = buildUser(UUID.randomUUID(), "owner@example.com");

            when(brandRepository.findById(brandId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> brandKybService.updateDocumentDraft(brandId, "BUSINESS_REGISTRATION_CERTIFICATE", new BrandDocKybRequest(null, null, null, null, "note", List.of(), List.of(), List.of()), user))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND));
        }

        @Test
        @DisplayName("brand không ở trạng thái DRAFT ném AppException INVALID_STATE")
        void updateDocumentDraft_brandNotDraft_shouldThrowInvalidState() {
            UUID id = UUID.randomUUID();
            User user = buildUser(id, "owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.ACTIVE, user);

            when(brandRepository.findById(brand.getId())).thenReturn(Optional.of(brand));

            assertThatThrownBy(() -> brandKybService.updateDocumentDraft(brand.getId(), "BUSINESS_REGISTRATION_CERTIFICATE", new BrandDocKybRequest(null, null, null, null, "note", List.of(), List.of(), List.of()), user))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.INVALID_STATE));
        }

        @Test
        @DisplayName("user không phải owner ném AppException FORBIDDEN")
        void updateDocumentDraft_notOwner_shouldThrowForbidden() {
            User owner = buildUser(UUID.randomUUID(), "owner@example.com");
            User other = buildUser(UUID.randomUUID(), "other@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.DRAFT, owner);

            when(brandRepository.findById(brand.getId())).thenReturn(Optional.of(brand));

            assertThatThrownBy(() -> brandKybService.updateDocumentDraft(brand.getId(), "BUSINESS_REGISTRATION_CERTIFICATE", new BrandDocKybRequest(null, null, null, null, "note", List.of(), List.of(), List.of()), other))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN));
        }

        @Test
        @DisplayName("tổng số lượng file sau khi cập nhật vượt quá giới hạn ném AppException FILE_LIMIT")
        void updateDocumentDraft_exceedLimit_shouldThrowFileLimit() {
            UUID id = UUID.randomUUID();
            User user = buildUser(id, "owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.DRAFT, user);

            UUID mId1 = UUID.randomUUID();
            UUID mId2 = UUID.randomUUID();
            VerificationMedia media1 = VerificationMedia.builder().id(mId1).fileUrl("url1").build();
            VerificationMedia media2 = VerificationMedia.builder().id(mId2).fileUrl("url2").build();
            BrandDocument doc = BrandDocument.builder()
                    .brand(brand)
                    .documentType(BrandDocumentType.BUSINESS_REGISTRATION_CERTIFICATE)
                    .mediaList(new ArrayList<>(List.of(media1, media2)))
                    .build();
            MultipartFile file = mock(MultipartFile.class);
            when(file.isEmpty()).thenReturn(false);

            when(brandRepository.findById(brand.getId())).thenReturn(Optional.of(brand));
            when(brandDocumentRepository.findByBrandAndDocumentType(brand, BrandDocumentType.BUSINESS_REGISTRATION_CERTIFICATE))
                    .thenReturn(Optional.of(doc));

            assertThatThrownBy(() -> brandKybService.updateDocumentDraft(brand.getId(), "BUSINESS_REGISTRATION_CERTIFICATE", new BrandDocKybRequest(null, null, null, null, "note", List.of(file), List.of(mId1, mId2), List.of()), user))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.FILE_LIMIT));
        }
    }

    @Nested
    @DisplayName("submit")
    class SubmitTests {

        @Test
        @DisplayName("hồ sơ brand và primary cinema hợp lệ gửi duyệt thành công chuyển sang PENDING")
        void submit_validDraft_shouldSubmitSuccessfully() {
            UUID id = UUID.randomUUID();
            User user = buildUser(id, "owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.DRAFT, user);
            BrandDocument doc = BrandDocument.builder()
                    .brand(brand)
                    .verificationStatus(VerificationStatus.DRAFT)
                    .build();
            brand.getDocuments().add(doc);

            Cinema primaryCinema = buildCinema(UUID.randomUUID(), "Cinema A", CinemaStatus.DRAFT, brand, true);
            CinemaDocument cinemaDoc = CinemaDocument.builder()
                    .cinema(primaryCinema)
                    .verificationStatus(VerificationStatus.DRAFT)
                    .build();
            primaryCinema.getDocuments().add(cinemaDoc);

            when(brandRepository.findById(brand.getId())).thenReturn(Optional.of(brand));
            when(cinemaRepository.findByBrand_IdAndIsPrimaryTrue(brand.getId())).thenReturn(Optional.of(primaryCinema));
            when(cinemaDocumentRepository.findAllByCinema_Id(primaryCinema.getId())).thenReturn(List.of(cinemaDoc));
            when(brandRepository.save(brand)).thenReturn(brand);

            BrandKybSubmitResponse response = brandKybService.submit(brand.getId(), user);

            assertThat(response).isNotNull();
            assertThat(response.status()).isEqualTo(BrandStatus.PENDING);

            verify(brandRepository).save(argThat(b -> 
                    b.getStatus() == BrandStatus.PENDING &&
                    b.getDocuments().stream().allMatch(d -> d.getVerificationStatus() == VerificationStatus.PENDING)
            ));
            verify(cinemaRepository).save(argThat(c -> 
                    c.getStatus() == CinemaStatus.PENDING
            ));
            verify(cinemaDocumentRepository).saveAll(argThat(docs -> 
                    java.util.stream.StreamSupport.stream(docs.spliterator(), false)
                            .allMatch(d -> d.getVerificationStatus() == VerificationStatus.PENDING)
            ));
        }

        @Test
        @DisplayName("không tìm thấy brand ném AppException NOT_FOUND")
        void submit_brandNotFound_shouldThrowNotFound() {
            UUID brandId = UUID.randomUUID();
            User user = buildUser(UUID.randomUUID(), "owner@example.com");

            when(brandRepository.findById(brandId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> brandKybService.submit(brandId, user))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND));
        }

        @Test
        @DisplayName("trạng thái brand không phải DRAFT ném AppException INVALID_STATE")
        void submit_brandNotDraft_shouldThrowInvalidState() {
            UUID id = UUID.randomUUID();
            User user = buildUser(id, "owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.ACTIVE, user);

            when(brandRepository.findById(brand.getId())).thenReturn(Optional.of(brand));

            assertThatThrownBy(() -> brandKybService.submit(brand.getId(), user))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.INVALID_STATE));
        }

        @Test
        @DisplayName("user không phải owner ném AppException FORBIDDEN")
        void submit_notOwner_shouldThrowForbidden() {
            User owner = buildUser(UUID.randomUUID(), "owner@example.com");
            User other = buildUser(UUID.randomUUID(), "other@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.DRAFT, owner);

            when(brandRepository.findById(brand.getId())).thenReturn(Optional.of(brand));

            assertThatThrownBy(() -> brandKybService.submit(brand.getId(), other))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN));
        }

        @Test
        @DisplayName("có tài liệu chưa chuyển về trạng thái DRAFT ném AppException INVALID_STATE")
        void submit_documentNotDraft_shouldThrowInvalidState() {
            UUID id = UUID.randomUUID();
            User user = buildUser(id, "owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.DRAFT, user);
            BrandDocument doc = BrandDocument.builder()
                    .brand(brand)
                    .verificationStatus(VerificationStatus.PENDING)
                    .build();
            brand.getDocuments().add(doc);

            when(brandRepository.findById(brand.getId())).thenReturn(Optional.of(brand));

            assertThatThrownBy(() -> brandKybService.submit(brand.getId(), user))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.INVALID_STATE));
        }

        @Test
        @DisplayName("không tìm thấy primary cinema ném AppException INVALID_STATE")
        void submit_primaryCinemaNotFound_shouldThrowInvalidState() {
            UUID id = UUID.randomUUID();
            User user = buildUser(id, "owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.DRAFT, user);

            when(brandRepository.findById(brand.getId())).thenReturn(Optional.of(brand));
            when(cinemaRepository.findByBrand_IdAndIsPrimaryTrue(brand.getId())).thenReturn(Optional.empty());

            assertThatThrownBy(() -> brandKybService.submit(brand.getId(), user))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.INVALID_STATE));
        }

        @Test
        @DisplayName("trạng thái primary cinema không phải DRAFT ném AppException INVALID_STATE")
        void submit_primaryCinemaNotDraft_shouldThrowInvalidState() {
            UUID id = UUID.randomUUID();
            User user = buildUser(id, "owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.DRAFT, user);
            Cinema primaryCinema = buildCinema(UUID.randomUUID(), "Cinema A", CinemaStatus.ACTIVE, brand, true);

            when(brandRepository.findById(brand.getId())).thenReturn(Optional.of(brand));
            when(cinemaRepository.findByBrand_IdAndIsPrimaryTrue(brand.getId())).thenReturn(Optional.of(primaryCinema));

            assertThatThrownBy(() -> brandKybService.submit(brand.getId(), user))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.INVALID_STATE));
        }
    }

    @Nested
    @DisplayName("getMyBrand")
    class GetMyBrandTests {

        @Test
        @DisplayName("trả về thông tin brand và primary cinema của user sở hữu thành công")
        void getMyBrand_exists_shouldReturnBrandKybOwnerResponse() {
            User user = buildUser(UUID.randomUUID(), "owner@example.com");
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.DRAFT, user);
            Cinema cinema = buildCinema(UUID.randomUUID(), "Cinema A", CinemaStatus.DRAFT, brand, true);

            when(brandRepository.findTop1ByOwner(user)).thenReturn(Optional.of(brand));
            when(cinemaRepository.findByBrand_IdAndIsPrimaryTrue(brand.getId())).thenReturn(Optional.of(cinema));

            BrandKybOwnerResponse response = brandKybService.getMyBrand(user);

            assertThat(response).isNotNull();
            assertThat(response.name()).isEqualTo("Brand A");
            assertThat(response.primaryCinema()).isNotNull();
            assertThat(((Object) response.primaryCinema()).toString()).contains("Cinema A");
        }

        @Test
        @DisplayName("trả về null khi user chưa sở hữu brand nào")
        void getMyBrand_notExists_shouldReturnNull() {
            User user = buildUser(UUID.randomUUID(), "owner@example.com");
            when(brandRepository.findTop1ByOwner(user)).thenReturn(Optional.empty());

            BrandKybOwnerResponse response = brandKybService.getMyBrand(user);

            assertThat(response).isNull();
        }
    }
}
