package com.n4marco.omotickbsserver.cinema.service;

import com.n4marco.omotickbsserver.cinema.dto.*;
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

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class CinemaKybService {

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
    public CinemaKybCreateResponse createInfoDraft(UUID brandId, CinemaKybCreateRequest request, MultipartFile logoFile) {
        Brand brand = brandRepository.findById(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));

        // Không cho phép thêm rạp khi brand đang chờ duyệt
        if (brand.getStatus() == BrandStatus.PENDING) {
            throw new AppException(ErrorCode.INVALID_STATE);
        }

        Cinema cinema = Cinema.builder()
                .name(request.name())
                .description(request.description())
                .hotline(request.hotline())
                .address(request.address())
                .logoUrl(request.sameAsBrand()
                        ? brand.getLogoUrl()
                        : storageService.uploadFile(logoFile, StorageService.BRAND_DOCS_FOLDER))
                .provinceName(request.provinceName())
                .lat(request.lat())
                .lng(request.lng())
                .status(CinemaStatus.DRAFT)
                .isPrimary(true)
                .brand(brand)
                .build();

        return CinemaKybCreateResponse.from(cinemaRepository.save(cinema));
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
    public CinemaKybUpdateResponse updateInfoDraft(UUID cinemaId, CinemaKybUpdateRequest request) {
        Cinema cinema = cinemaRepository.findById(cinemaId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));

        if (cinema.getStatus() != CinemaStatus.DRAFT) {
            throw new AppException(ErrorCode.INVALID_STATE);
        }

        if (request.name() != null) {
            if (request.name().isBlank()) throw new AppException(ErrorCode.VALIDATION);
            cinema.setName(request.name());
        }
        if (request.description() != null) {
            cinema.setDescription(request.description());
        }
        if (request.hotline() != null) {
            cinema.setHotline(request.hotline());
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
        if (request.lng() != null) {
            cinema.setLng(request.lng());
        }
        return CinemaKybUpdateResponse.from(cinemaRepository.save(cinema));
    }

    /**
     * Tải lên tài liệu pháp lý cho một loại tài liệu cụ thể của Cinema.
     *
     * @param     * @param note Ghi chú về tài liệu
     * @param documentNumber Số tài liệu
     * @param request DTO chứa metadata tài liệu
     * @return Danh sách ID của các tài liệu đã tải lên
     * @throws AppException nếu ID không hợp lệ hoặc tải file thất bại
     */
    @Transactional
    public CinemaDocKybUploadResponse uploadDocumentsDraft(
            UUID cinemaId,
            String documentType,
            List<MultipartFile> files,
            CinemaDocKybRequest request
    ) {
        Cinema cinema = cinemaRepository.findById(cinemaId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));

        if (cinema.getStatus() != CinemaStatus.DRAFT) {
            throw new AppException(ErrorCode.INVALID_STATE);
        }

        CinemaDocumentType docType = CinemaDocumentType.valueOf(documentType);

        // Không cho upload nếu đã tồn tại
        if (cinemaDocumentRepository.existsByCinemaAndDocumentType(cinema, docType)) {
            throw new AppException(ErrorCode.CONFLICT);
        }

        // Normalize
        List<MultipartFile> newFiles = files == null ? List.of() : files.stream()
                .filter(file -> file != null && !file.isEmpty())
                .toList();

        validateFileLimit(docType, newFiles.size());

        // Lưu doc
        CinemaDocument doc = CinemaDocument.builder()
                .cinema(cinema)
                .documentType(docType)
                .documentNumber(request != null ? request.documentNumber() : null)
                .legalRepresentativeName(request != null ? request.legalRepresentativeName() : null)
                .issueDate(request != null && request.issueDate() != null ? LocalDate.parse(request.issueDate()) : null)
                .expiryDate(request != null && request.expiryDate() != null ? LocalDate.parse(request.expiryDate()) : null)
                .documentNote(request != null ? request.note() : null)
                .build();
        cinemaDocumentRepository.save(doc);
        cinema.getDocuments().add(doc);

        uploadAndAttachFiles(doc, newFiles);

        return CinemaDocKybUploadResponse.from(cinemaDocumentRepository.save(doc));
    }

    /**
     * Cập nhật tài liệu pháp lý cho Cinema.
     *
     * @param cinemaId ID của cinema
     * @param documentType Loại tài liệu
     * @param files Danh sách file tải lên mới
     * @param retainedIds Danh sách ID các file muốn giữ lại
     * @param deletedIds Danh sách ID các file muốn xóa
     * @param request DTO chứa metadata tài liệu
     * @return Danh sách ID của các tài liệu sau khi cập nhật
     * @throws AppException nếu số lượng file vượt quá giới hạn
     */
    @Transactional
    public CinemaDocKybUpdateResponse updateDocumentDraft(
            UUID cinemaId,
            String documentType,
            List<MultipartFile> files,
            List<UUID> retainedIds,
            List<UUID> deletedIds,
            CinemaDocKybRequest request
    ) {
        Cinema cinema = cinemaRepository.findById(cinemaId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));
        if (cinema.getStatus() != CinemaStatus.DRAFT) {
            throw new AppException(ErrorCode.INVALID_STATE);
        }

        CinemaDocumentType docType = CinemaDocumentType.valueOf(documentType);

        CinemaDocument currentDoc = cinemaDocumentRepository.findByCinemaAndDocumentType(cinema, docType)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));

        // Normalize
        List<MultipartFile> newFiles = files == null ? List.of() : files.stream()
                .filter(file -> file != null && !file.isEmpty())
                .toList();
        List<UUID> safeRetainedIds = retainedIds == null ? List.of() : retainedIds;
        List<UUID> safeDeletedIds = deletedIds == null ? List.of() : deletedIds;

        int finalFileCount = safeRetainedIds.size() + newFiles.size();
        validateFileLimit(docType, finalFileCount);

        // Nếu không có file nào thì xóa document, xóa files
        if (finalFileCount == 0) {
            for (VerificationMedia m : currentDoc.getMediaList()) {
                storageService.deleteFile(m.getFileUrl());
            }
            cinema.getDocuments().remove(currentDoc);
            cinemaDocumentRepository.delete(currentDoc);
            cinemaDocumentRepository.flush();
            return null;
        }

        // Cập nhật các trường metadata khác
        currentDoc.setDocumentNote(request != null ? request.note() : null);
        currentDoc.setDocumentNumber(request != null ? request.documentNumber() : null);
        currentDoc.setLegalRepresentativeName(request != null ? request.legalRepresentativeName() : null);
        currentDoc.setIssueDate(request != null && request.issueDate() != null ? LocalDate.parse(request.issueDate()) : null);
        currentDoc.setExpiryDate(request != null && request.expiryDate() != null ? LocalDate.parse(request.expiryDate()) : null);

        // Xóa các file yêu cầu xóa
        if (!safeDeletedIds.isEmpty()) {
            currentDoc.getMediaList().stream()
                    .filter(m -> safeDeletedIds.contains(m.getId()))
                    .forEach(m -> storageService.deleteFile(m.getFileUrl()));
        }

        // Cập nhật lại danh sách media (giữ lại các file hợp lệ)
        currentDoc.getMediaList().removeIf(
                m -> safeDeletedIds.contains(m.getId()) || !safeRetainedIds.contains(m.getId())
        );

        // Upload các file mới lên
        uploadAndAttachFiles(currentDoc, newFiles);

        return CinemaDocKybUpdateResponse.from(cinemaDocumentRepository.save(currentDoc));
    }

    /**
     * Gửi hồ sơ rạp chiếu phim để chờ phê duyệt.
     *
     * @param cinemaId ID của rạp cần gửi
     * @return Đối tượng chứa thông tin rạp sau khi gửi thành công
     * @throws AppException nếu không tìm thấy rạp hoặc rạp không ở trạng thái DRAFT
     */
    @Transactional
    public CinemaKybSubmitResponse submit(UUID cinemaId, User currentUser) {
        Cinema cinema = cinemaRepository.findById(cinemaId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));

        if (cinema.getStatus() != CinemaStatus.DRAFT) {
            throw new AppException(ErrorCode.INVALID_STATE);
        }

        cinema.setStatus(CinemaStatus.PENDING);
        cinema.setSubmittedAt(OffsetDateTime.now());

        return CinemaKybSubmitResponse.from(cinemaRepository.save(cinema));
    }

    /**
     * Lấy chi tiết hồ sơ KYB của rạp.
     *
     * @param cinemaId ID của rạp
     * @return Chi tiết hồ sơ KYB
     * @throws AppException nếu không tìm thấy rạp
     */
    @Transactional(readOnly = true)
    public CinemaKybOwnerDetailResponse getCinemaKybDetail(UUID cinemaId) {
        Cinema cinema = cinemaRepository.findById(cinemaId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));
        return CinemaKybOwnerDetailResponse.from(cinema);
    }

    /**
     * Trả về danh sách rạp thuộc brand.
     *
     * @param brandId ID của brand
     * @return Danh sách các rạp thuộc brand
     * @throws AppException nếu không tìm thấy Brand
     */
    @Transactional(readOnly = true)
    public List<CinemaKybOwnerSummaryResponse> getCinemasByBrand(UUID brandId) {
        List<Cinema> cinemas =  cinemaRepository.findAllByBrand_Id(brandId);

        return cinemas.stream()
                .map(CinemaKybOwnerSummaryResponse::from)
                .toList();
    }

    // Private helper methods ----------------------------------------------------

    private void validateFileLimit(CinemaDocumentType docType, int totalFiles) {
        int maxFiles = switch (docType) {
            case PREMISES_LEASE_CONTRACT, BRANCH_BUSINESS_CERTIFICATE,
                 FIRE_SAFETY_CERTIFICATE, FOOD_SAFETY_LICENSE, CINEMA_LOCATION_LICENSE -> 1;
        };
        if (totalFiles > maxFiles) {
            throw new AppException(ErrorCode.FILE_LIMIT);
        }
    }

    private void uploadAndAttachFiles(CinemaDocument doc, List<MultipartFile> files) {
        for (MultipartFile file : files) {
            MediaType fileType = MediaUtil.resolveMediaType(file);
            String fileUrl = storageService.uploadFile(file, StorageService.CINEMA_DOCS_FOLDER);

            VerificationMedia media = VerificationMedia.builder()
                    .cinemaDocument(doc)
                    .fileUrl(fileUrl)
                    .fileType(fileType)
                    .build();

            doc.getMediaList().add(media);
            verificationMediaRepository.save(media);
        }
    }
}
