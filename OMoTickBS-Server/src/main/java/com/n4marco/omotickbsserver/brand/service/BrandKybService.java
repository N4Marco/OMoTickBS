package com.n4marco.omotickbsserver.brand.service;

import com.n4marco.omotickbsserver.brand.dto.*;
import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandDocument;
import com.n4marco.omotickbsserver.brand.entity.BrandDocumentType;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;
import com.n4marco.omotickbsserver.brand.repository.BrandDocumentRepository;
import com.n4marco.omotickbsserver.brand.repository.BrandRepository;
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
import com.n4marco.omotickbsserver.shared.util.MediaUtil;
import com.n4marco.omotickbsserver.shared.service.StorageService;
import com.n4marco.omotickbsserver.user.entity.User;
import com.n4marco.omotickbsserver.user.repository.UserRoleScopeRepository;
import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class BrandKybService {

    private final BrandRepository brandRepository;
    private final BrandDocumentRepository brandDocumentRepository;
    private final CinemaRepository cinemaRepository;
    private final CinemaDocumentRepository cinemaDocumentRepository;
    private final VerificationMediaRepository verificationMediaRepository;
    private final UserRoleScopeRepository userRoleScopeRepository;

    private final StorageService storageService;

    /**
     * Kiểm tra tên brand bị trùng trong danh sách các brand đang active.
     *
     * @param name Tên brand so sánh
     * @param brandId Id brand so sánh, brandId null có nghĩa là chưa tạo draft, nếu có thì đang là draft.
     * @return true nếu trùng, false nếu không trùng
     */
    public CheckNameResponse checkName(String name, UUID brandId) {
        boolean exists;
        // Nếu là draft muốn đổi thông tin thì phải check trùng cả trong pending và active
        if (brandId != null) {
            Brand brand = brandRepository.findById(brandId).orElse(null);
            if (brand != null && brand.getStatus() != BrandStatus.ACTIVE) {
                exists = brandRepository.existsByNameIgnoreCaseAndStatusInAndIdNot(
                        name, List.of(BrandStatus.PENDING, BrandStatus.ACTIVE), brandId
                );
            } else {
                exists = brandRepository.existsByNameIgnoreCaseAndIdNot(name, brandId);
            }
        } else {
            exists = brandRepository.existsByNameIgnoreCaseAndStatus(name, BrandStatus.ACTIVE);
        }

        return new CheckNameResponse(exists);
    }

    /**
     * Tạo mới bản nháp hồ sơ Brand.
     *
     * @param request Thông tin cơ bản để tạo Brand (tên, mô tả)
     * @param currentUser Người dùng đang thực hiện yêu cầu
     * @return Đối tượng chứa thông tin Brand vừa tạo
     * @throws AppException nếu tên Brand đã tồn tại và đang hoạt động
     */
    @Transactional
    public BrandKybCreateResponse createInfoDraft(BrandKybCreateRequest request, User currentUser) {
        // Ràng buộc: tài khoản chỉ được thuộc 1 scope brand
        if (userRoleScopeRepository.existsByUserAndBrandIsNotNull(currentUser)) {
            throw new AppException(ErrorCode.CONFLICT);
        }

        // Ràng buộc: tài khoản chỉ được tạo 1 brand (không phân biệt trạng thái)
        if (brandRepository.existsByOwner(currentUser)) {
            throw new AppException(ErrorCode.CONFLICT);
        }

        if (brandRepository.existsByNameIgnoreCaseAndStatusIn(
                request.getName(), List.of(BrandStatus.PENDING, BrandStatus.ACTIVE))
        ) {
            throw new AppException(ErrorCode.CONFLICT);
        }

        Brand brand = Brand.builder()
                .name(request.getName())
                .description(request.getDescription())
                .hotline(request.getHotline())
                .owner(currentUser)
                .status(BrandStatus.DRAFT)
                .logoUrl(request.getLogo() != null
                        ? storageService.uploadFile(request.getLogo(), StorageService.BRAND_DOCS_FOLDER)
                        : null)
                .build();

        return BrandKybCreateResponse.from(brandRepository.save(brand));
    }

    /**
     * Cập nhật thông tin cơ bản cho Brand đang ở trạng thái ACTIVE.
     *
     * @param brandId ID của Brand cần cập nhật
     * @param request Thông tin cập nhật (tên, mô tả, yêu cầu xóa logo)
     * @param currentUser user thực hiện hành động
     * @return Đối tượng chứa thông tin Brand sau khi cập nhật
     * @throws AppException nếu Brand không tồn tại, không ở trạng thái ACTIVE hoặc tên Brand mới đã bị trùng
     */
    @Transactional
    public BrandKybUpdateResponse updateInfoDraft(
            UUID brandId,
            BrandKybUpdateRequest request,
            User currentUser
    ) {
        Brand brand = brandRepository.findById(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));
        // Trong trường hợp update draft, chỉ owner có quyền. Nếu là active thì check bằng permission brand:update.
        if (brand.getStatus() == BrandStatus.DRAFT && !brand.getOwner().getId().equals(currentUser.getId())) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }
        if (brand.getStatus() == BrandStatus.PENDING) {
            throw new AppException(ErrorCode.INVALID_STATE);
        }

        if (request.getName() != null) {
            if (request.getName().isBlank()) {
                throw new AppException(ErrorCode.VALIDATION);
            }
            // Nếu là draft muốn đổi thông tin thì phải check trùng cả trong pending và active
            if (brand.getStatus() != BrandStatus.ACTIVE) {
                if (brandRepository.existsByNameIgnoreCaseAndStatusInAndIdNot(
                        request.getName(), List.of(BrandStatus.PENDING, BrandStatus.ACTIVE), brand.getId())
                ) {
                    throw new AppException(ErrorCode.CONFLICT);
                }
            } else {
                if (brandRepository.existsByNameIgnoreCaseAndIdNot(request.getName(), brand.getId())) {
                    throw new AppException(ErrorCode.CONFLICT);
                }
            }
            brand.setName(request.getName());
        }

        MultipartFile logoFile = request.getLogo();
        if (logoFile != null && !logoFile.isEmpty()) {
            String logoUrl = storageService.uploadFile(logoFile, StorageService.BRAND_LOGOS_FOLDER);
            brand.setLogoUrl(logoUrl);
        } else if (request.getRemoveLogo() != null && request.getRemoveLogo()) {
            brand.setLogoUrl(null);
        }

        if (request.getDescription() != null) {
            brand.setDescription(request.getDescription().isEmpty() ? null : request.getDescription());
        }
        if (request.getHotline() != null) {
            brand.setHotline(request.getHotline().isEmpty() ? null : request.getHotline());
        }
        return BrandKybUpdateResponse.from(brandRepository.save(brand));
    }

    /**
     * Tải lên tài liệu pháp lý cho một loại tài liệu cụ thể của Brand.
     *
     * @param brandId ID của Brand
     * @param documentType Loại tài liệu (VD: BUSINESS_REGISTRATION_CERTIFICATE)
     * @param request Dữ liệu gửi lên
     * @param currentUser user thực hiện hành động
     * @return Danh sách ID của các tài liệu đã tải lên
     * @throws AppException nếu ID không hợp lệ hoặc tải file thất bại
     */
    @Transactional
    public BrandDocKybUploadResponse uploadDocumentsDraft(
            UUID brandId,
            String documentType,
            BrandDocKybRequest request,
            User currentUser
    ) {
        Brand brand = brandRepository.findById(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));
        // Nếu đang draft thì chỉ owner được upload/update document
        if (brand.getStatus() == BrandStatus.DRAFT && !brand.getOwner().getId().equals(currentUser.getId())) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }
        BrandDocumentType docType = BrandDocumentType.valueOf(documentType);

        // Không cho upload nếu đã tồn tại
        if (brandDocumentRepository.existsByBrandAndDocumentType(brand, docType)) {
            throw new AppException(ErrorCode.CONFLICT);
        }

        // Normalize
        List<MultipartFile> files = request != null ? request.getNewFiles() : null;
        List<MultipartFile> newFiles = files == null ? List.of() : files.stream()
                .filter(file -> file != null && !file.isEmpty())
                .toList();

        validateFileLimit(docType, newFiles.size());

        // Lưu doc
        BrandDocument doc = BrandDocument.builder()
                .brand(brand)
                .documentType(docType)
                .verificationStatus(VerificationStatus.DRAFT)
                .documentNumber(request != null && request.getDocumentNumber() != null && !request.getDocumentNumber().isEmpty() ? request.getDocumentNumber() : null)
                .legalRepresentativeName(request != null && request.getLegalRepresentativeName() != null && !request.getLegalRepresentativeName().isEmpty() ? request.getLegalRepresentativeName() : null)
                .issueDate(request != null && request.getIssueDate() != null && !request.getIssueDate().isEmpty() ? LocalDate.parse(request.getIssueDate()) : null)
                .expiryDate(request != null && request.getExpiryDate() != null && !request.getExpiryDate().isEmpty() ? LocalDate.parse(request.getExpiryDate()) : null)
                .documentNote(request != null && request.getNote() != null && !request.getNote().isEmpty() ? request.getNote() : null)
                .build();
        brandDocumentRepository.save(doc);
        brand.getDocuments().add(doc);

        uploadAndAttachFiles(doc, newFiles);

        return BrandDocKybUploadResponse.from(brandDocumentRepository.save(doc));
    }

    /**
     * Cập nhật tài liệu pháp lý cho Brand (hỗ trợ giữ lại, xóa bớt hoặc thêm mới file).
     *
     * @param brandId ID của Brand
     * @param documentType Loại tài liệu
     * @param request DTO chứa metadata tài liệu
     * @param currentUser user thực hiện hành động
     * @return Danh sách ID của các tài liệu sau khi cập nhật
     * @throws AppException nếu số lượng file vượt quá giới hạn
     */
    @Transactional
    public BrandDocKybUpdateResponse updateDocumentDraft(
            UUID brandId,
            String documentType,
            BrandDocKybRequest request,
            User currentUser
    ) {
        Brand brand = brandRepository.findById(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));

        if (brand.getStatus() != BrandStatus.DRAFT) {
            throw new AppException(ErrorCode.INVALID_STATE);
        }

        // Nếu đang draft thì chỉ owner được upload/update document
        if (!brand.getOwner().getId().equals(currentUser.getId())) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }

        BrandDocumentType docType = BrandDocumentType.valueOf(documentType);

        BrandDocument currentDoc = brandDocumentRepository.findByBrandAndDocumentType(brand, docType)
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
            brand.getDocuments().remove(currentDoc);
            brandDocumentRepository.delete(currentDoc);
            brandDocumentRepository.flush();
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

        // Upload files trong Multipart
        uploadAndAttachFiles(currentDoc, newFiles);

        return BrandDocKybUpdateResponse.from(brandDocumentRepository.save(currentDoc));
    }

    /**
     * Gửi hồ sơ đăng ký Brand để chờ phê duyệt.
     *
     * @param brandId ID của Brand cần gửi
     * @param currentUser user thực hiện hành động
     * @return Đối tượng chứa thông tin Brand sau khi gửi thành công
     * @throws AppException nếu Brand không tồn tại hoặc không ở trạng thái DRAFT
     */
    @Transactional
    public BrandKybSubmitResponse submit(UUID brandId, User currentUser) {
        Brand brand = brandRepository.findById(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));
        if (brand.getStatus() != BrandStatus.DRAFT) {
            throw new AppException(ErrorCode.INVALID_STATE);
        }
        if (!brand.getOwner().getId().equals(currentUser.getId())) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }

        List<BrandDocument> documents = brand.getDocuments();

        if (documents.stream().anyMatch(doc -> doc.getVerificationStatus() != VerificationStatus.DRAFT)) {
            throw new AppException(ErrorCode.INVALID_STATE);
        }
        
        // Tìm và validate primary cinema
        Cinema primaryCinema = cinemaRepository.findByBrand_IdAndIsPrimaryTrue(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_STATE));
        if (primaryCinema.getStatus() != CinemaStatus.DRAFT) {
            throw new AppException(ErrorCode.INVALID_STATE);
        }

        OffsetDateTime now = OffsetDateTime.now();

        // Submit Brand
        brand.setStatus(BrandStatus.PENDING);
        brand.setSubmittedAt(now);
        brand.setRejectionMessage(null);
        documents.forEach(doc -> {
            doc.setVerificationStatus(VerificationStatus.PENDING);
            doc.setDocumentNote(null);
        });
        brand.setDocuments(documents);
        Brand savedBrand = brandRepository.save(brand);

        // Submit Primary Cinema
        primaryCinema.setStatus(CinemaStatus.PENDING);
        primaryCinema.setSubmittedAt(now);
        primaryCinema.setRejectionMessage(null);
        List<CinemaDocument> cinemaDocs = cinemaDocumentRepository.findAllByCinema_Id(primaryCinema.getId());
        cinemaDocs.forEach(doc -> {
            doc.setVerificationStatus(VerificationStatus.PENDING);
            doc.setDocumentNote(null);
        });
        cinemaDocumentRepository.saveAll(cinemaDocs);
        cinemaRepository.save(primaryCinema);

        return BrandKybSubmitResponse.from(savedBrand);
    }

    /**
     * Lấy hồ sơ Brand thuộc về người dùng hiện tại.
     *
     * @param currentUser Người dùng đang thực hiện yêu cầu
     * @return Brand của user, hoặc null nếu chưa có
     */
    @Transactional(readOnly = true)
    public BrandKybOwnerResponse getMyBrand(User currentUser) {
        Brand brand = brandRepository.findTop1ByOwner(currentUser)
                .orElse(null);
        if (brand == null) {
            return null;
        }
        Cinema cinema = cinemaRepository.findByBrand_IdAndIsPrimaryTrue(brand.getId())
                .orElse(null);
        return BrandKybOwnerResponse.from(brand, cinema);

    }

    // Private helper methods

    private void validateFileLimit(BrandDocumentType docType, int totalFiles) {
        int maxFiles = switch (docType) {
            case BUSINESS_REGISTRATION_CERTIFICATE -> 2;
            case FILM_SCREENING_LICENSE, TRADEMARK_CERTIFICATE -> 1;
        };
        if (totalFiles > maxFiles) {
            throw new AppException(ErrorCode.FILE_LIMIT);
        }
    }

    private void uploadAndAttachFiles(BrandDocument doc, List<MultipartFile> files) {
        for (MultipartFile file : files) {
            MediaType fileType = MediaUtil.resolveMediaType(file);
            String fileUrl = storageService.uploadFile(file, StorageService.BRAND_DOCS_FOLDER);

            VerificationMedia media = VerificationMedia.builder()
                    .brandDocument(doc)
                    .fileUrl(fileUrl)
                    .fileType(fileType)
                    .build();

            doc.getMediaList().add(media);
            verificationMediaRepository.save(media);
        }
    }
}
