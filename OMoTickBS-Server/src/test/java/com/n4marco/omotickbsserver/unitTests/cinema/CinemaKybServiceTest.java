package com.n4marco.omotickbsserver.unitTests.cinema;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;
import com.n4marco.omotickbsserver.brand.repository.BrandRepository;
import com.n4marco.omotickbsserver.cinema.dto.*;
import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocument;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocumentType;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;
import com.n4marco.omotickbsserver.cinema.repository.CinemaDocumentRepository;
import com.n4marco.omotickbsserver.cinema.repository.CinemaRepository;
import com.n4marco.omotickbsserver.cinema.service.CinemaKybService;
import com.n4marco.omotickbsserver.shared.entity.VerificationMedia;
import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.exception.ErrorCode;
import com.n4marco.omotickbsserver.shared.repository.VerificationMediaRepository;
import com.n4marco.omotickbsserver.shared.service.StorageService;
import com.n4marco.omotickbsserver.user.entity.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CinemaKybServiceTest {

    @Mock private BrandRepository brandRepository;
    @Mock private CinemaRepository cinemaRepository;
    @Mock private CinemaDocumentRepository cinemaDocumentRepository;
    @Mock private VerificationMediaRepository verificationMediaRepository;
    @Mock private StorageService storageService;
    @InjectMocks private CinemaKybService cinemaKybService;

    private User buildUser(UUID id, String email) {
        return User.builder()
                .id(id)
                .email(email)
                .fullName("Test User")
                .isActive(true)
                .build();
    }

    private Brand buildBrand(UUID id, String name, BrandStatus status) {
        return Brand.builder()
                .id(id)
                .name(name)
                .logoUrl("http://brand.logo/logo.png")
                .status(status)
                .documents(new ArrayList<>())
                .build();
    }

    private Cinema buildCinema(UUID id, String name, CinemaStatus status, Brand brand) {
        return Cinema.builder()
                .id(id)
                .name(name)
                .status(status)
                .brand(brand)
                .logoUrl("http://cinema.logo/logo.png")
                .address("Some Address")
                .provinceName("Ho Chi Minh City")
                .lat(BigDecimal.TEN)
                .lng(BigDecimal.TEN)
                .documents(new ArrayList<>())
                .build();
    }

    @Nested
    @DisplayName("createInfoDraft")
    class CreateInfoDraftTests {

        @Test
        @DisplayName("thông tin rạp hợp lệ và sameAsBrand true tạo thành công bản nháp sử dụng logo của brand")
        void createInfoDraft_sameAsBrand_shouldCreateUsingBrandLogo() {
            UUID brandId = UUID.randomUUID();
            Brand brand = buildBrand(brandId, "Brand A", BrandStatus.ACTIVE);
            CinemaKybCreateRequest request = new CinemaKybCreateRequest("Cinema A", true, "Desc", "19001", "Addr", "HCM", BigDecimal.ONE, BigDecimal.ONE, null);

            when(brandRepository.findById(brandId)).thenReturn(Optional.of(brand));
            when(cinemaRepository.save(any(Cinema.class))).thenAnswer(i -> {
                Cinema c = i.getArgument(0);
                c.setId(UUID.randomUUID());
                return c;
            });

            CinemaKybCreateResponse response = cinemaKybService.createInfoDraft(brandId, request);

            assertThat(response).isNotNull();
            assertThat(response.name()).isEqualTo("Cinema A");
            verify(cinemaRepository).save(argThat(c -> c.getLogoUrl().equals(brand.getLogoUrl())));
            verifyNoInteractions(storageService);
        }

        @Test
        @DisplayName("thông tin rạp hợp lệ và sameAsBrand false tạo thành công bản nháp và tải lên logo riêng")
        void createInfoDraft_customLogo_shouldCreateAndUploadLogo() {
            UUID brandId = UUID.randomUUID();
            Brand brand = buildBrand(brandId, "Brand A", BrandStatus.ACTIVE);
            MultipartFile logoFile = mock(MultipartFile.class);
            CinemaKybCreateRequest request = new CinemaKybCreateRequest("Cinema A", false, "Desc", "19001", "Addr", "HCM", BigDecimal.ONE, BigDecimal.ONE, logoFile);

            when(brandRepository.findById(brandId)).thenReturn(Optional.of(brand));
            when(storageService.uploadFile(logoFile, StorageService.BRAND_DOCS_FOLDER)).thenReturn("http://custom.logo");
            when(cinemaRepository.save(any(Cinema.class))).thenAnswer(i -> {
                Cinema c = i.getArgument(0);
                c.setId(UUID.randomUUID());
                return c;
            });

            CinemaKybCreateResponse response = cinemaKybService.createInfoDraft(brandId, request);

            assertThat(response).isNotNull();
            assertThat(response.name()).isEqualTo("Cinema A");
            verify(storageService).uploadFile(logoFile, StorageService.BRAND_DOCS_FOLDER);
            verify(cinemaRepository).save(argThat(c -> c.getLogoUrl().equals("http://custom.logo")));
        }

        @Test
        @DisplayName("không tìm thấy brand ném AppException NOT_FOUND")
        void createInfoDraft_brandNotFound_shouldThrowNotFound() {
            UUID brandId = UUID.randomUUID();
            CinemaKybCreateRequest request = new CinemaKybCreateRequest("Cinema A", true, "Desc", "19001", "Addr", "HCM", BigDecimal.ONE, BigDecimal.ONE, null);

            when(brandRepository.findById(brandId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cinemaKybService.createInfoDraft(brandId, request))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND));
        }

        @Test
        @DisplayName("brand đang ở trạng thái PENDING ném AppException INVALID_STATE")
        void createInfoDraft_brandIsPending_shouldThrowInvalidState() {
            UUID brandId = UUID.randomUUID();
            Brand brand = buildBrand(brandId, "Brand A", BrandStatus.PENDING);
            CinemaKybCreateRequest request = new CinemaKybCreateRequest("Cinema A", true, "Desc", "19001", "Addr", "HCM", BigDecimal.ONE, BigDecimal.ONE, null);

            when(brandRepository.findById(brandId)).thenReturn(Optional.of(brand));

            assertThatThrownBy(() -> cinemaKybService.createInfoDraft(brandId, request))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.INVALID_STATE));
        }
    }

    @Nested
    @DisplayName("updateInfoDraft")
    class UpdateInfoDraftTests {

        @Test
        @DisplayName("thông tin hợp lệ cập nhật thành công bản nháp rạp")
        void updateInfoDraft_validRequest_shouldUpdateSuccessfully() {
            UUID cinemaId = UUID.randomUUID();
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.ACTIVE);
            Cinema cinema = buildCinema(cinemaId, "Old Name", CinemaStatus.DRAFT, brand);
            CinemaKybUpdateRequest request = new CinemaKybUpdateRequest();
            request.setName(Optional.of("New Name"));
            request.setDescription(Optional.of("New Desc"));
            request.setHotline(Optional.of("12345"));
            request.setAddress(Optional.of("New Addr"));
            request.setProvinceName(Optional.of("New Prov"));
            request.setLat(Optional.of(BigDecimal.ONE));
            request.setLng(Optional.of(BigDecimal.ONE));

            when(cinemaRepository.findById(cinemaId)).thenReturn(Optional.of(cinema));
            when(cinemaRepository.save(any(Cinema.class))).thenAnswer(i -> i.getArgument(0));

            CinemaKybUpdateResponse response = cinemaKybService.updateInfoDraft(cinemaId, request);

            assertThat(response).isNotNull();
            assertThat(response.name()).isEqualTo("New Name");
            assertThat(response.address()).isEqualTo("New Addr");
            assertThat(response.provinceName()).isEqualTo("New Prov");

            verify(cinemaRepository).save(argThat(c -> 
                    "New Name".equals(c.getName()) &&
                    "New Desc".equals(c.getDescription()) &&
                    "12345".equals(c.getHotline()) &&
                    "New Addr".equals(c.getAddress()) &&
                    "New Prov".equals(c.getProvinceName())
            ));
        }

        @Test
        @DisplayName("không tìm thấy rạp ném AppException NOT_FOUND")
        void updateInfoDraft_cinemaNotFound_shouldThrowNotFound() {
            UUID cinemaId = UUID.randomUUID();
            CinemaKybUpdateRequest request = new CinemaKybUpdateRequest();
            request.setName(Optional.of("New Name"));

            when(cinemaRepository.findById(cinemaId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cinemaKybService.updateInfoDraft(cinemaId, request))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND));
        }

        @Test
        @DisplayName("rạp không ở trạng thái DRAFT ném AppException INVALID_STATE")
        void updateInfoDraft_notDraft_shouldThrowInvalidState() {
            UUID cinemaId = UUID.randomUUID();
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.ACTIVE);
            Cinema cinema = buildCinema(cinemaId, "Cinema A", CinemaStatus.ACTIVE, brand);
            CinemaKybUpdateRequest request = new CinemaKybUpdateRequest();
            request.setName(Optional.of("New Name"));

            when(cinemaRepository.findById(cinemaId)).thenReturn(Optional.of(cinema));

            assertThatThrownBy(() -> cinemaKybService.updateInfoDraft(cinemaId, request))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.INVALID_STATE));
        }

        @Test
        @DisplayName("các trường bắt buộc (name, address, provinceName) bị trống ném AppException VALIDATION")
        void updateInfoDraft_fieldsBlank_shouldThrowValidation() {
            UUID cinemaId = UUID.randomUUID();
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.ACTIVE);
            Cinema cinema = buildCinema(cinemaId, "Cinema A", CinemaStatus.DRAFT, brand);

            when(cinemaRepository.findById(cinemaId)).thenReturn(Optional.of(cinema));

            // blank name
            CinemaKybUpdateRequest req1 = new CinemaKybUpdateRequest();
            req1.setName(Optional.of(" "));
            assertThatThrownBy(() -> cinemaKybService.updateInfoDraft(cinemaId, req1))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.VALIDATION));

            // blank address
            CinemaKybUpdateRequest req2 = new CinemaKybUpdateRequest();
            req2.setAddress(Optional.of(" "));
            assertThatThrownBy(() -> cinemaKybService.updateInfoDraft(cinemaId, req2))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.VALIDATION));

            // blank provinceName
            CinemaKybUpdateRequest req3 = new CinemaKybUpdateRequest();
            req3.setProvinceName(Optional.of(" "));
            assertThatThrownBy(() -> cinemaKybService.updateInfoDraft(cinemaId, req3))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.VALIDATION));
        }
    }

    @Nested
    @DisplayName("uploadDocumentsDraft")
    class UploadDocumentsDraftTests {

        @Test
        @DisplayName("tải tài liệu rạp thành công khi trạng thái là DRAFT")
        void uploadDocumentsDraft_validRequest_shouldUploadSuccessfully() {
            UUID cinemaId = UUID.randomUUID();
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.ACTIVE);
            Cinema cinema = buildCinema(cinemaId, "Cinema A", CinemaStatus.DRAFT, brand);
            MultipartFile file = mock(MultipartFile.class);
            when(file.isEmpty()).thenReturn(false);
            when(file.getContentType()).thenReturn("image/png");

            when(cinemaRepository.findById(cinemaId)).thenReturn(Optional.of(cinema));
            when(cinemaDocumentRepository.existsByCinemaAndDocumentType(cinema, CinemaDocumentType.BRANCH_BUSINESS_CERTIFICATE)).thenReturn(false);
            when(storageService.uploadFile(eq(file), anyString())).thenReturn("http://file.url");
            when(cinemaDocumentRepository.save(any(CinemaDocument.class))).thenAnswer(i -> {
                CinemaDocument doc = i.getArgument(0);
                doc.setId(UUID.randomUUID());
                return doc;
            });

            CinemaDocKybUploadResponse response = cinemaKybService.uploadDocumentsDraft(cinemaId, "BRANCH_BUSINESS_CERTIFICATE", new CinemaDocKybRequest(null, null, null, null, "note", List.of(file), null, null));

            assertThat(response).isNotNull();
            verify(cinemaDocumentRepository, times(2)).save(any(CinemaDocument.class));
            verify(verificationMediaRepository).save(any(VerificationMedia.class));
        }

        @Test
        @DisplayName("không tìm thấy rạp ném AppException NOT_FOUND")
        void uploadDocumentsDraft_cinemaNotFound_shouldThrowNotFound() {
            UUID cinemaId = UUID.randomUUID();
            when(cinemaRepository.findById(cinemaId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cinemaKybService.uploadDocumentsDraft(cinemaId, "BRANCH_BUSINESS_CERTIFICATE", new CinemaDocKybRequest(null, null, null, null, "note", List.of(), null, null)))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND));
        }

        @Test
        @DisplayName("rạp không ở trạng thái DRAFT ném AppException INVALID_STATE")
        void uploadDocumentsDraft_notDraft_shouldThrowInvalidState() {
            UUID cinemaId = UUID.randomUUID();
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.ACTIVE);
            Cinema cinema = buildCinema(cinemaId, "Cinema A", CinemaStatus.ACTIVE, brand);

            when(cinemaRepository.findById(cinemaId)).thenReturn(Optional.of(cinema));

            assertThatThrownBy(() -> cinemaKybService.uploadDocumentsDraft(cinemaId, "BRANCH_BUSINESS_CERTIFICATE", new CinemaDocKybRequest(null, null, null, null, "note", List.of(), null, null)))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.INVALID_STATE));
        }

        @Test
        @DisplayName("loại tài liệu đã tồn tại cho rạp ném AppException CONFLICT")
        void uploadDocumentsDraft_docTypeAlreadyExists_shouldThrowConflict() {
            UUID cinemaId = UUID.randomUUID();
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.ACTIVE);
            Cinema cinema = buildCinema(cinemaId, "Cinema A", CinemaStatus.DRAFT, brand);

            when(cinemaRepository.findById(cinemaId)).thenReturn(Optional.of(cinema));
            when(cinemaDocumentRepository.existsByCinemaAndDocumentType(cinema, CinemaDocumentType.BRANCH_BUSINESS_CERTIFICATE)).thenReturn(true);

            assertThatThrownBy(() -> cinemaKybService.uploadDocumentsDraft(cinemaId, "BRANCH_BUSINESS_CERTIFICATE", new CinemaDocKybRequest(null, null, null, null, "note", List.of(), null, null)))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.CONFLICT));
        }

        @Test
        @DisplayName("số lượng file vượt quá giới hạn cho phép ném AppException FILE_LIMIT")
        void uploadDocumentsDraft_exceedLimit_shouldThrowFileLimit() {
            UUID cinemaId = UUID.randomUUID();
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.ACTIVE);
            Cinema cinema = buildCinema(cinemaId, "Cinema A", CinemaStatus.DRAFT, brand);
            MultipartFile f1 = mock(MultipartFile.class);
            MultipartFile f2 = mock(MultipartFile.class);
            when(f1.isEmpty()).thenReturn(false);
            when(f2.isEmpty()).thenReturn(false);

            when(cinemaRepository.findById(cinemaId)).thenReturn(Optional.of(cinema));
            when(cinemaDocumentRepository.existsByCinemaAndDocumentType(cinema, CinemaDocumentType.BRANCH_BUSINESS_CERTIFICATE)).thenReturn(false);

            assertThatThrownBy(() -> cinemaKybService.uploadDocumentsDraft(cinemaId, "BRANCH_BUSINESS_CERTIFICATE", new CinemaDocKybRequest(null, null, null, null, "note", List.of(f1, f2), null, null)))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.FILE_LIMIT));
        }
    }

    @Nested
    @DisplayName("updateDocumentDraft")
    class UpdateDocumentDraftTests {

        @Test
        @DisplayName("cập nhật tài liệu rạp thành công (giữ lại, xóa và thêm file mới)")
        void updateDocumentDraft_validRequest_shouldUpdateSuccessfully() {
            UUID cinemaId = UUID.randomUUID();
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.ACTIVE);
            Cinema cinema = buildCinema(cinemaId, "Cinema A", CinemaStatus.DRAFT, brand);

            UUID mediaId2 = UUID.randomUUID();
            VerificationMedia media2 = VerificationMedia.builder().id(mediaId2).fileUrl("url2").build();
            CinemaDocument doc = CinemaDocument.builder()
                    .cinema(cinema)
                    .documentType(CinemaDocumentType.BRANCH_BUSINESS_CERTIFICATE)
                    .mediaList(new ArrayList<>(List.of(media2)))
                    .build();

            MultipartFile file = mock(MultipartFile.class);
            when(file.isEmpty()).thenReturn(false);
            when(file.getContentType()).thenReturn("image/png");

            when(cinemaRepository.findById(cinemaId)).thenReturn(Optional.of(cinema));
            when(cinemaDocumentRepository.findByCinemaAndDocumentType(cinema, CinemaDocumentType.BRANCH_BUSINESS_CERTIFICATE))
                    .thenReturn(Optional.of(doc));
            when(storageService.uploadFile(eq(file), anyString())).thenReturn("url3");
            when(cinemaDocumentRepository.save(doc)).thenReturn(doc);

            CinemaDocKybUpdateResponse response = cinemaKybService.updateDocumentDraft(
                    cinemaId, "BRANCH_BUSINESS_CERTIFICATE", new CinemaDocKybRequest(null, null, null, null, "new note", List.of(file), List.of(), List.of(mediaId2)));

            assertThat(response).isNotNull();
            assertThat(response.documentNote()).isEqualTo("new note");
            verify(storageService).deleteFile("url2");
            verify(verificationMediaRepository).save(any(VerificationMedia.class));
            verify(cinemaDocumentRepository).save(argThat(d -> "new note".equals(d.getDocumentNote())));
        }

        @Test
        @DisplayName("xóa tài liệu và file đi kèm thành công khi không còn file nào được giữ lại")
        void updateDocumentDraft_noFilesRemaining_shouldDeleteDocument() {
            UUID cinemaId = UUID.randomUUID();
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.ACTIVE);
            Cinema cinema = buildCinema(cinemaId, "Cinema A", CinemaStatus.DRAFT, brand);

            UUID mediaId1 = UUID.randomUUID();
            VerificationMedia media1 = VerificationMedia.builder().id(mediaId1).fileUrl("url1").build();
            CinemaDocument doc = CinemaDocument.builder()
                    .cinema(cinema)
                    .documentType(CinemaDocumentType.BRANCH_BUSINESS_CERTIFICATE)
                    .mediaList(new ArrayList<>(List.of(media1)))
                    .build();
            cinema.getDocuments().add(doc);

            when(cinemaRepository.findById(cinemaId)).thenReturn(Optional.of(cinema));
            when(cinemaDocumentRepository.findByCinemaAndDocumentType(cinema, CinemaDocumentType.BRANCH_BUSINESS_CERTIFICATE))
                    .thenReturn(Optional.of(doc));

            CinemaDocKybUpdateResponse response = cinemaKybService.updateDocumentDraft(
                    cinemaId, "BRANCH_BUSINESS_CERTIFICATE", new CinemaDocKybRequest(null, null, null, null, "new note", List.of(), List.of(), List.of(mediaId1)));

            assertThat(response).isNull();
            assertThat(cinema.getDocuments()).doesNotContain(doc);
            verify(storageService).deleteFile("url1");
            verify(cinemaDocumentRepository).delete(doc);
        }

        @Test
        @DisplayName("không tìm thấy rạp hoặc tài liệu ném AppException NOT_FOUND")
        void updateDocumentDraft_notFound_shouldThrowNotFound() {
            UUID cinemaId = UUID.randomUUID();
            when(cinemaRepository.findById(cinemaId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cinemaKybService.updateDocumentDraft(cinemaId, "BRANCH_BUSINESS_CERTIFICATE", new CinemaDocKybRequest(null, null, null, null, "note", List.of(), List.of(), List.of())))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND));
        }

        @Test
        @DisplayName("rạp không ở trạng thái DRAFT ném AppException INVALID_STATE")
        void updateDocumentDraft_notDraft_shouldThrowInvalidState() {
            UUID cinemaId = UUID.randomUUID();
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.ACTIVE);
            Cinema cinema = buildCinema(cinemaId, "Cinema A", CinemaStatus.ACTIVE, brand);

            when(cinemaRepository.findById(cinemaId)).thenReturn(Optional.of(cinema));

            assertThatThrownBy(() -> cinemaKybService.updateDocumentDraft(cinemaId, "BRANCH_BUSINESS_CERTIFICATE", new CinemaDocKybRequest(null, null, null, null, "note", List.of(), List.of(), List.of())))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.INVALID_STATE));
        }

        @Test
        @DisplayName("tổng số lượng file sau khi cập nhật vượt quá giới hạn ném AppException FILE_LIMIT")
        void updateDocumentDraft_exceedLimit_shouldThrowFileLimit() {
            UUID cinemaId = UUID.randomUUID();
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.ACTIVE);
            Cinema cinema = buildCinema(cinemaId, "Cinema A", CinemaStatus.DRAFT, brand);

            UUID mediaId1 = UUID.randomUUID();
            UUID mediaId2 = UUID.randomUUID();
            VerificationMedia media1 = VerificationMedia.builder().id(mediaId1).fileUrl("url1").build();
            VerificationMedia media2 = VerificationMedia.builder().id(mediaId2).fileUrl("url2").build();
            CinemaDocument doc = CinemaDocument.builder()
                    .cinema(cinema)
                    .documentType(CinemaDocumentType.BRANCH_BUSINESS_CERTIFICATE)
                    .mediaList(new ArrayList<>(List.of(media1, media2)))
                    .build();

            MultipartFile file = mock(MultipartFile.class);
            when(file.isEmpty()).thenReturn(false);

            when(cinemaRepository.findById(cinemaId)).thenReturn(Optional.of(cinema));
            when(cinemaDocumentRepository.findByCinemaAndDocumentType(cinema, CinemaDocumentType.BRANCH_BUSINESS_CERTIFICATE))
                    .thenReturn(Optional.of(doc));

            assertThatThrownBy(() -> cinemaKybService.updateDocumentDraft(cinemaId, "BRANCH_BUSINESS_CERTIFICATE", new CinemaDocKybRequest(null, null, null, null, "note", List.of(file), List.of(mediaId1, mediaId2), List.of())))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.FILE_LIMIT));
        }
    }

    @Nested
    @DisplayName("submit")
    class SubmitTests {

        @Test
        @DisplayName("rạp nháp hợp lệ gửi duyệt thành công chuyển trạng thái sang PENDING")
        void submit_validDraft_shouldSubmitSuccessfully() {
            UUID cinemaId = UUID.randomUUID();
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.ACTIVE);
            Cinema cinema = buildCinema(cinemaId, "Cinema A", CinemaStatus.DRAFT, brand);
            User user = buildUser(UUID.randomUUID(), "admin@example.com");

            when(cinemaRepository.findById(cinemaId)).thenReturn(Optional.of(cinema));
            when(cinemaRepository.save(any(Cinema.class))).thenAnswer(i -> i.getArgument(0));

            CinemaKybSubmitResponse response = cinemaKybService.submit(cinemaId, user);

            assertThat(response).isNotNull();
            assertThat(response.status()).isEqualTo(CinemaStatus.PENDING);

            verify(cinemaRepository).save(argThat(c -> 
                    c.getStatus() == CinemaStatus.PENDING &&
                    c.getSubmittedAt() != null
            ));
        }

        @Test
        @DisplayName("không tìm thấy rạp ném AppException NOT_FOUND")
        void submit_cinemaNotFound_shouldThrowNotFound() {
            UUID cinemaId = UUID.randomUUID();
            User user = buildUser(UUID.randomUUID(), "admin@example.com");

            when(cinemaRepository.findById(cinemaId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cinemaKybService.submit(cinemaId, user))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND));
        }

        @Test
        @DisplayName("rạp không ở trạng thái DRAFT ném AppException INVALID_STATE")
        void submit_notDraft_shouldThrowInvalidState() {
            UUID cinemaId = UUID.randomUUID();
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.ACTIVE);
            Cinema cinema = buildCinema(cinemaId, "Cinema A", CinemaStatus.ACTIVE, brand);
            User user = buildUser(UUID.randomUUID(), "admin@example.com");

            when(cinemaRepository.findById(cinemaId)).thenReturn(Optional.of(cinema));

            assertThatThrownBy(() -> cinemaKybService.submit(cinemaId, user))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.INVALID_STATE));
        }
    }

    @Nested
    @DisplayName("getCinemaKybDetail")
    class GetCinemaKybDetailTests {

        @Test
        @DisplayName("tìm thấy rạp trả về thông tin chi tiết KYB thành công")
        void getCinemaKybDetail_exists_shouldReturnDetail() {
            UUID cinemaId = UUID.randomUUID();
            Brand brand = buildBrand(UUID.randomUUID(), "Brand A", BrandStatus.ACTIVE);
            Cinema cinema = buildCinema(cinemaId, "Cinema A", CinemaStatus.DRAFT, brand);

            when(cinemaRepository.findById(cinemaId)).thenReturn(Optional.of(cinema));

            CinemaKybOwnerDetailResponse response = cinemaKybService.getCinemaKybDetail(cinemaId);

            assertThat(response).isNotNull();
            assertThat(response.id()).isEqualTo(cinemaId);
            assertThat(response.name()).isEqualTo("Cinema A");
        }

        @Test
        @DisplayName("không tìm thấy rạp ném AppException NOT_FOUND")
        void getCinemaKybDetail_notFound_shouldThrowNotFound() {
            UUID cinemaId = UUID.randomUUID();
            when(cinemaRepository.findById(cinemaId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cinemaKybService.getCinemaKybDetail(cinemaId))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND));
        }
    }

    @Nested
    @DisplayName("getCinemasByBrand")
    class GetCinemasByBrandTests {

        @Test
        @DisplayName("trả về danh sách các rạp thuộc brand thành công")
        void getCinemasByBrand_shouldReturnList() {
            UUID brandId = UUID.randomUUID();
            Brand brand = buildBrand(brandId, "Brand A", BrandStatus.ACTIVE);
            Cinema cinema1 = buildCinema(UUID.randomUUID(), "Cinema 1", CinemaStatus.ACTIVE, brand);
            Cinema cinema2 = buildCinema(UUID.randomUUID(), "Cinema 2", CinemaStatus.PENDING, brand);

            when(cinemaRepository.findAllByBrand_Id(brandId)).thenReturn(List.of(cinema1, cinema2));

            List<CinemaKybOwnerSummaryResponse> response = cinemaKybService.getCinemasByBrand(brandId);

            assertThat(response).hasSize(2);
            assertThat(response.get(0).name()).isEqualTo("Cinema 1");
            assertThat(response.get(1).name()).isEqualTo("Cinema 2");
        }
    }
}
