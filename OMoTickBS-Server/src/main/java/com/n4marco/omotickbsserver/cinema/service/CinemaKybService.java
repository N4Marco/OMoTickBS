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
import com.n4marco.omotickbsserver.shared.entity.VerificationStatus;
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
    public CinemaKybCreateResponse createInfoDraft(UUID brandId, CinemaKybCreateRequest request) {
        Brand brand = brandRepository.findById(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));

        // Không cho phép thêm rạp khi brand đang chờ duyệt
        if (brand.getStatus() == BrandStatus.PENDING) {
            throw new AppException(ErrorCode.INVALID_STATE);
        }

        Cinema cinema = Cinema.builder()
                .name(request.getName())
                .description(request.getDescription())
                .hotline(request.getHotline())
                .address(request.getAddress())
                .logoUrl(request.getSameAsBrand()
                        ? brand.getLogoUrl()
                        : request.getLogo() != null
                                ? storageService.uploadFile(request.getLogo(), StorageService.BRAND_DOCS_FOLDER)
                                : null)
                .provinceName(request.getProvinceName())
                .lat(request.getLat())
                .lng(request.getLng())
                .status(CinemaStatus.DRAFT)
                .isPrimary(!cinemaRepository.existsByBrand_Id(brandId))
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

        if (request.getName() != null) {
            String name = request.getName();
            if (name.isBlank()) throw new AppException(ErrorCode.VALIDATION);
            cinema.setName(name);
        }
        if (request.getDescription() != null) {
            cinema.setDescription(request.getDescription());
        }
        if (request.getHotline() != null) {
            cinema.setHotline(request.getHotline());
        }
        if (request.getAddress() != null) {
            String address = request.getAddress();
            if (address.isBlank()) throw new AppException(ErrorCode.VALIDATION);
            cinema.setAddress(address);
        }
        if (request.getProvinceName() != null) {
            String provinceName = request.getProvinceName();
            if (provinceName.isBlank()) throw new AppException(ErrorCode.VALIDATION);
            cinema.setProvinceName(provinceName);
        }
        if (request.getLat() != null) {
            cinema.setLat(request.getLat());
        }
        if (request.getLng() != null) {
            cinema.setLng(request.getLng());
        }

        // Cập nhật logo
        if (Boolean.TRUE.equals(request.getRemoveLogo())) {
            if (cinema.getLogoUrl() != null && (cinema.getBrand() == null || !cinema.getLogoUrl().equals(cinema.getBrand().getLogoUrl()))) {
                storageService.deleteFile(cinema.getLogoUrl());
            }
            cinema.setLogoUrl(null);
        } else if (Boolean.TRUE.equals(request.getSameAsBrand())) {
            cinema.setLogoUrl(cinema.getBrand().getLogoUrl());
        } else if (request.getLogo() != null && !request.getLogo().isEmpty()) {
            String logoUrl = storageService.uploadFile(request.getLogo(), StorageService.BRAND_LOGOS_FOLDER);
            cinema.setLogoUrl(logoUrl);
        }

        return CinemaKybUpdateResponse.from(cinemaRepository.save(cinema));
    }

    /**
     * Tải lên tài liệu pháp lý cho một loại tài liệu cụ thể của Cinema.
     *
     * @param request DTO chứa metadata tài liệu
     * @return Danh sách ID của các tài liệu đã tải lên
     * @throws AppException nếu ID không hợp lệ hoặc tải file thất bại
     */
    @Transactional
    public CinemaDocKybUploadResponse uploadDocumentsDraft(
            UUID cinemaId,
            String documentType,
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
        List<MultipartFile> files = request != null ? request.getNewFiles() : null;
        List<MultipartFile> newFiles = files == null ? List.of() : files.stream()
                .filter(file -> file != null && !file.isEmpty())
                .toList();

        validateFileLimit(docType, newFiles.size());

        // Lưu doc
        CinemaDocument doc = CinemaDocument.builder()
                .cinema(cinema)
                .documentType(docType)
                .verificationStatus(VerificationStatus.DRAFT)
                .documentNumber(request != null && request.getDocumentNumber() != null && !request.getDocumentNumber().isEmpty() ? request.getDocumentNumber() : null)
                .legalRepresentativeName(request != null && request.getLegalRepresentativeName() != null && !request.getLegalRepresentativeName().isEmpty() ? request.getLegalRepresentativeName() : null)
                .issueDate(request != null && request.getIssueDate() != null && !request.getIssueDate().isEmpty() ? LocalDate.parse(request.getIssueDate()) : null)
                .expiryDate(request != null && request.getExpiryDate() != null && !request.getExpiryDate().isEmpty() ? LocalDate.parse(request.getExpiryDate()) : null)
                .documentNote(request != null && request.getNote() != null && !request.getNote().isEmpty() ? request.getNote() : null)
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
     * @param request DTO chứa metadata tài liệu
     * @return Danh sách ID của các tài liệu sau khi cập nhật
     * @throws AppException nếu số lượng file vượt quá giới hạn
     */
    @Transactional
    public CinemaDocKybUpdateResponse updateDocumentDraft(
            UUID cinemaId,
            String documentType,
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
        List<MultipartFile> files = request != null ? request.getNewFiles() : null;
        List<MultipartFile> newFiles = files == null ? List.of() : files.stream()
                .filter(file -> file != null && !file.isEmpty())
                .toList();
        List<UUID> retainedIds = request != null ? request.getRetainedIds() : null;
        List<UUID> deletedIds = request != null ? request.getDeletedIds() : null;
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

        if (request != null) {
            if (request.getNote() != null) currentDoc.setDocumentNote(request.getNote().isEmpty() ? null : request.getNote());
            if (request.getDocumentNumber() != null) currentDoc.setDocumentNumber(request.getDocumentNumber().isEmpty() ? null : request.getDocumentNumber());
            if (request.getLegalRepresentativeName() != null) currentDoc.setLegalRepresentativeName(request.getLegalRepresentativeName().isEmpty() ? null : request.getLegalRepresentativeName());
            if (request.getIssueDate() != null) currentDoc.setIssueDate(request.getIssueDate().isEmpty() ? null : LocalDate.parse(request.getIssueDate()));
            if (request.getExpiryDate() != null) currentDoc.setExpiryDate(request.getExpiryDate().isEmpty() ? null : LocalDate.parse(request.getExpiryDate()));
        }

        currentDoc.setVerificationStatus(VerificationStatus.DRAFT);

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
    public CinemaKybSubmitResponse submit(UUID cinemaId) {
        Cinema cinema = cinemaRepository.findById(cinemaId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));

        if (cinema.getStatus() != CinemaStatus.DRAFT) {
            throw new AppException(ErrorCode.INVALID_STATE);
        }

        List<CinemaDocument> documents = cinema.getDocuments();
        if (documents.stream().anyMatch(doc -> doc.getVerificationStatus() != VerificationStatus.DRAFT)) {
            throw new AppException(ErrorCode.INVALID_STATE);
        }

        OffsetDateTime now = OffsetDateTime.now();
        cinema.setStatus(CinemaStatus.PENDING);
        cinema.setSubmittedAt(now);
        cinema.setRejectionMessage(null);

        documents.forEach(doc -> {
            doc.setVerificationStatus(VerificationStatus.PENDING);
            doc.setDocumentNote(null);
        });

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
