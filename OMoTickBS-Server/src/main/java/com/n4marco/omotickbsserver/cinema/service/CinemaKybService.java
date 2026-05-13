package com.n4marco.omotickbsserver.cinema.service;

import com.n4marco.omotickbsserver.brand.dto.DocumentUploadResponse;
import com.n4marco.omotickbsserver.cinema.dto.CreateCinemaRequest;
import com.n4marco.omotickbsserver.cinema.dto.CreateCinemaResponse;
import com.n4marco.omotickbsserver.cinema.dto.UpdateCinemaRequest;
import com.n4marco.omotickbsserver.cinema.dto.CinemaResponse;
import com.n4marco.omotickbsserver.brand.entity.Brand;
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
import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.exception.ErrorCode;
import com.n4marco.omotickbsserver.shared.repository.VerificationMediaRepository;
import com.n4marco.omotickbsserver.shared.service.StorageService;
import com.n4marco.omotickbsserver.shared.util.MediaUtil;
import com.n4marco.omotickbsserver.user.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.OffsetDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class CinemaKybService {

    private static final String CINEMA_DOCS_FOLDER = "cinemas/documents";

    private final BrandRepository brandRepository;
    private final CinemaRepository cinemaRepository;

    private final CinemaDocumentRepository cinemaDocumentRepository;
    private final VerificationMediaRepository verificationMediaRepository;

    private final StorageService storageService;

    /**
     * Tạo chi nhánh rạp mới cho brand.
     *
     * @param brandId ID của brand
     * @param request Thông tin cơ bản của rạp
     * @return Thông tin rạp vừa tạo
     * @throws AppException nếu không tìm thấy Brand hoặc Brand đang ở trạng thái chờ duyệt/bị khóa
     */
    @Transactional
    public CreateCinemaResponse createInfoDraft(UUID brandId, CreateCinemaRequest request) {
        Brand brand = brandRepository.findById(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));

        // Không cho phép thêm rạp khi brand đang chờ duyệt
        if (brand.getStatus() == BrandStatus.PENDING) {
            throw new AppException(ErrorCode.INVALID_STATE);
        }

        // Rạp đầu tiên của brand → is_primary = true
        boolean isPrimary = !cinemaRepository.existsByBrand_BrandId(brandId);

        Cinema cinema = Cinema.builder()
                .brand(brand)
                .name(request.name())
                .address(request.address())
                .provinceName(request.provinceName())
                .lat(request.lat())
                .longitude(request.longitude())
                .status(CinemaStatus.DRAFT)
                .isPrimary(isPrimary)
                .build();
        cinemaRepository.save(cinema);

        return CreateCinemaResponse.from(cinema);
    }

    /**
     * Cập nhật thông tin cơ bản cho rạp đang ở trạng thái DRAFT.
     *
     * @param cinemaId ID của rạp cần cập nhật
     * @param request Thông tin cập nhật (tên, địa chỉ, toạ độ, ...)
     * @return Đối tượng chứa thông tin rạp sau khi cập nhật
     * @throws AppException nếu không tìm thấy rạp hoặc rạp không ở trạng thái DRAFT
     */
    @Transactional
    public CinemaResponse updateInfoDraft(UUID cinemaId, UpdateCinemaRequest request) {
        Cinema cinema = cinemaRepository.findById(cinemaId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));

        if (cinema.getStatus() != CinemaStatus.DRAFT) {
            throw new AppException(ErrorCode.INVALID_STATE);
        }

        if (request.name() != null) {
            if (request.name().isBlank()) throw new AppException(ErrorCode.VALIDATION);
            cinema.setName(request.name());
        }
        if (request.address() != null) {
            if (request.address().isBlank()) throw new AppException(ErrorCode.VALIDATION);
            cinema.setAddress(request.address());
        }
        if (request.provinceName() != null) {
            if (request.provinceName().isBlank()) throw new AppException(ErrorCode.VALIDATION);
            cinema.setProvinceName(request.provinceName());
        }
        if (request.lat() != null) {
            cinema.setLat(request.lat());
        }
        if (request.longitude() != null) {
            cinema.setLongitude(request.longitude());
        }
        return CinemaResponse.from(cinemaRepository.save(cinema));
    }

    /**
     * Tải lên tài liệu pháp lý cho một loại tài liệu cụ thể của Cinema.
     *
     * @param cinemaId ID của cinema
     * @param documentType Loại tài liệu (VD: BUSINESS_REGISTRATION_CERTIFICATE)
     * @param files Danh sách file tải lên
     * @param note Ghi chú về tài liệu
     * @return Danh sách ID của các tài liệu đã tải lên
     * @throws AppException nếu ID không hợp lệ hoặc tải file thất bại
     */
    @Transactional
    public DocumentUploadResponse uploadDocumentsDraft(
            UUID cinemaId,
            String documentType,
            List<MultipartFile> files,
            String note
    ) {
        return handleDocumentUpdate(cinemaId, documentType, files, List.of(), List.of(), note);
    }

    /**
     * Cập nhật tài liệu pháp lý cho Brand.
     *
     * @param cinemaId ID của cinema
     * @param documentType Loại tài liệu
     * @param files Danh sách file tải lên mới
     * @param retainedIds Danh sách ID các file muốn giữ lại
     * @param deletedIds Danh sách ID các file muốn xóa
     * @param note Ghi chú về tài liệu
     * @return Danh sách ID của các tài liệu sau khi cập nhật
     * @throws AppException nếu số lượng file vượt quá giới hạn
     */
    @Transactional
    public DocumentUploadResponse updateDocumentDraft(
            UUID cinemaId,
            String documentType,
            List<MultipartFile> files,
            List<UUID> retainedIds,
            List<UUID> deletedIds,
            String note
    ) {
        return handleDocumentUpdate(cinemaId, documentType, files, retainedIds, deletedIds, note);
    }

    private DocumentUploadResponse handleDocumentUpdate(
            UUID cinemaId,
            String documentType,
            List<MultipartFile> files,
            List<UUID> retainedIds,
            List<UUID> deletedIds,
            String note
    ) {
        Cinema cinema = cinemaRepository.findById(cinemaId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));
        if (cinema.getStatus() != CinemaStatus.DRAFT) {
            throw new AppException(ErrorCode.INVALID_STATE);
        }

        CinemaDocumentType docType = CinemaDocumentType.valueOf(documentType);
        Optional<CinemaDocument> currentDoc = cinemaDocumentRepository.findByCinemaAndDocumentType(cinema, docType);

        // Normalize
        List<MultipartFile> newFiles = files == null ? List.of() : files.stream()
                .filter(file -> file != null && !file.isEmpty())
                .toList();
        List<UUID> safeRetainedIds = retainedIds == null ? List.of() : retainedIds;
        List<UUID> safeDeletedIds = deletedIds == null ? List.of() : deletedIds;

        // Kiểm tra vượt số lượng file
        int maxFiles = switch (docType) {
            case PREMISES_LEASE_CONTRACT, BRANCH_BUSINESS_CERTIFICATE, FIRE_SAFETY_CERTIFICATE, FOOD_SAFETY_LICENSE, CINEMA_LOCATION_LICENSE -> 1;
        };

        int finalFileCount = safeRetainedIds.size() + newFiles.size();
        if (finalFileCount > maxFiles) {
            throw new AppException(ErrorCode.FILE_LIMIT);
        }

        // Nếu không có file nào thì xóa document, xóa files
        if (finalFileCount == 0) {
            currentDoc.ifPresent(oldDoc -> {
                for (VerificationMedia m : oldDoc.getMediaList()) {
                    storageService.deleteFile(m.getFileUrl());
                }
                cinema.getDocuments().remove(oldDoc);
                cinemaDocumentRepository.delete(oldDoc);
                cinemaDocumentRepository.flush();
            });
            return new DocumentUploadResponse(List.of());
        }

        // Lưu doc
        CinemaDocument doc = currentDoc.orElseGet(() -> CinemaDocument.builder()
                .cinema(cinema)
                .documentType(docType)
                .build()
        );

        if (note != null) {
            doc.setDocumentNote(note.isBlank() ? null : note);
        }

        if (doc.getId() == null) {
            doc = cinemaDocumentRepository.save(doc);
            cinema.getDocuments().add(doc);
        }

        // Nếu trong danh sách xóa có thì xóa
        if (!safeDeletedIds.isEmpty()) {
            List<VerificationMedia> toDelete = doc.getMediaList().stream()
                    .filter(m -> safeDeletedIds.contains(m.getId()))
                    .toList();
            for (VerificationMedia m : toDelete) {
                storageService.deleteFile(m.getFileUrl());
                doc.getMediaList().remove(m);
            }
        }

        // Xóa những id bị chồng chéo không trong retained
        doc.getMediaList().removeIf(media -> !safeRetainedIds.contains(media.getId()));

        // Upload files trong Multipart
        for (MultipartFile file : newFiles) {
            MediaType fileType = MediaUtil.resolveMediaType(file.getOriginalFilename(), file.getContentType());
            String fileUrl = storageService.uploadFile(file, CINEMA_DOCS_FOLDER);

            VerificationMedia media = VerificationMedia.builder()
                    .cinemaDocument(doc)
                    .fileUrl(fileUrl)
                    .fileType(fileType)
                    .build();
            doc.getMediaList().add(media);
            verificationMediaRepository.save(media);
        }

        doc = cinemaDocumentRepository.save(doc);
        return new DocumentUploadResponse(List.of(doc.getId()));
    }

    /**
     * Gửi hồ sơ rạp chiếu phim để chờ phê duyệt.
     *
     * @param cinemaId ID của rạp cần gửi
     * @return Đối tượng chứa thông tin rạp sau khi gửi thành công
     * @throws AppException nếu không tìm thấy rạp hoặc rạp không ở trạng thái DRAFT
     */
    @Transactional
    public CinemaResponse submit(UUID cinemaId, User currentUser) {
        Cinema cinema = cinemaRepository.findById(cinemaId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));

        if (!cinema.getBrand().getOwner().equals(currentUser)) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }

        if (cinema.getStatus() != CinemaStatus.DRAFT) {
            throw new AppException(ErrorCode.INVALID_STATE);
        }

        cinema.setStatus(CinemaStatus.PENDING);
        cinema.setSubmittedAt(OffsetDateTime.now());

        return CinemaResponse.from(cinemaRepository.save(cinema));
    }

    /**
     * Trả về danh sách rạp thuộc brand.
     *
     * @param brandId ID của brand
     * @return Danh sách các rạp thuộc brand
     * @throws AppException nếu không tìm thấy Brand
     */
    @Transactional(readOnly = true)
    public List<CinemaResponse> getCinemasByBrand(UUID brandId) {
        List<Cinema> cinemas =  cinemaRepository.findAllByBrand_BrandId(brandId);

        return cinemas.stream().map(CinemaResponse::from).toList();
    }
}
