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

import java.time.OffsetDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class BrandKybService {

    private static final String BRAND_DOCS_FOLDER  = "brands/documents";
    private static final String BRAND_LOGOS_FOLDER = "brands/logos";

    private final BrandRepository brandRepository;
    private final BrandDocumentRepository brandDocumentRepository;
    private final CinemaRepository cinemaRepository;
    private final CinemaDocumentRepository cinemaDocumentRepository;
    private final VerificationMediaRepository verificationMediaRepository;

    private final StorageService storageService;
    private final UserRoleScopeRepository userRoleScopeRepository;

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
                exists = brandRepository.existsByNameIgnoreCaseAndStatusInAndBrandIdNot(
                        name, List.of(BrandStatus.PENDING, BrandStatus.ACTIVE), brandId
                );
            } else {
                exists = brandRepository.existsByNameIgnoreCaseAndBrandIdNot(name, brandId);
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
     * @param logoFile File logo tải lên (nếu có)
     * @return Đối tượng chứa thông tin Brand vừa tạo
     * @throws AppException nếu tên Brand đã tồn tại và đang hoạt động
     */
    @Transactional
    public BrandResponse createInfoDraft(CreateBrandRequest request, User currentUser, MultipartFile logoFile) {
        // Ràng buộc: tài khoản chỉ được thuộc 1 scope brand hoặc cinema
        if (userRoleScopeRepository.existsByUserAndBrandIsNotNull(currentUser)
                || userRoleScopeRepository.existsByUserAndCinemaIsNotNull(currentUser)) {
            throw new AppException(ErrorCode.ALREADY_EXISTS);
        }

        // Ràng buộc: tài khoản chỉ được tạo 1 brand (không phân biệt trạng thái)
        if (brandRepository.existsByOwner(currentUser)) {
            throw new AppException(ErrorCode.ALREADY_EXISTS);
        }

        if (brandRepository.existsByNameIgnoreCaseAndStatusIn(
                request.name(), List.of(BrandStatus.PENDING, BrandStatus.ACTIVE))
        ) {
            throw new AppException(ErrorCode.ALREADY_EXISTS);
        }

        String logoUrl = null;
        if (logoFile != null && !logoFile.isEmpty()) {
            logoUrl = storageService.uploadFile(logoFile, BRAND_LOGOS_FOLDER);
        }

        Brand brand = Brand.builder()
                .name(request.name())
                .description(request.description())
                .owner(currentUser)
                .status(BrandStatus.DRAFT)
                .logoUrl(logoUrl)
                .build();

        return BrandResponse.from(brandRepository.save(brand));
    }

    /**
     * Cập nhật thông tin cơ bản cho Brand đang ở trạng thái ACTIVE.
     *
     * @param brandId ID của Brand cần cập nhật
     * @param request Thông tin cập nhật (tên, mô tả, yêu cầu xóa logo)
     * @param logoFile File logo tải lên thay thế (nếu có)
     * @param currentUser user thực hiện hành động
     * @return Đối tượng chứa thông tin Brand sau khi cập nhật
     * @throws AppException nếu Brand không tồn tại, không ở trạng thái ACTIVE hoặc tên Brand mới đã bị trùng
     */
    @Transactional
    public BrandResponse updateBrand(
            UUID brandId,
            UpdateBrandRequest request,
            MultipartFile logoFile,
            User currentUser
    ) {
        Brand brand = brandRepository.findById(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));
        // Trong trường hợp update draft, chỉ owner có quyền. Nếu là active thì check bằng permission brand:update.
        if (brand.getStatus() == BrandStatus.DRAFT && brand.getOwner().getUserId() != currentUser.getUserId()) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }
        if (brand.getStatus() == BrandStatus.PENDING) {
            throw new AppException(ErrorCode.INVALID_STATE);
        }

        if (request.name() != null) {
            if (request.name().isBlank()) {
                throw new AppException(ErrorCode.VALIDATION);
            }
            // Nếu là draft muốn đổi thông tin thì phải check trùng cả trong pending và active
            if (brand.getStatus() != BrandStatus.ACTIVE) {
                if (brandRepository.existsByNameIgnoreCaseAndStatusInAndBrandIdNot(
                        request.name(), List.of(BrandStatus.PENDING, BrandStatus.ACTIVE), brand.getBrandId())
                ) {
                    throw new AppException(ErrorCode.ALREADY_EXISTS);
                }
            } else {
                if (brandRepository.existsByNameIgnoreCaseAndBrandIdNot(request.name(), brand.getBrandId())) {
                    throw new AppException(ErrorCode.ALREADY_EXISTS);
                }
            }
            brand.setName(request.name());
        }

        if (logoFile != null && !logoFile.isEmpty()) {
            String logoUrl = storageService.uploadFile(logoFile, BRAND_LOGOS_FOLDER);
            brand.setLogoUrl(logoUrl);
        } else if (request.removeLogo() == true) {
            brand.setLogoUrl(null);
        }

        if (request.description() != null) {
            brand.setDescription(request.description());
        }
        return BrandResponse.from(brandRepository.save(brand));
    }

    /**
     * Tải lên tài liệu pháp lý cho một loại tài liệu cụ thể của Brand.
     *
     * @param brandId ID của Brand
     * @param documentType Loại tài liệu (VD: BUSINESS_REGISTRATION_CERTIFICATE)
     * @param files Danh sách file tải lên
     * @param note Ghi chú về tài liệu
     * @param currentUser user thực hiện hành động
     * @return Danh sách ID của các tài liệu đã tải lên
     * @throws AppException nếu ID không hợp lệ hoặc tải file thất bại
     */
    @Transactional
    public DocumentUploadResponse uploadDocumentsDraft(
            UUID brandId,
            String documentType,
            List<MultipartFile> files,
            String note,
            User currentUser
    ) {
        return handleDocumentUpdate(brandId, documentType, files, List.of(), List.of(), note, currentUser);
    }

    /**
     * Cập nhật tài liệu pháp lý cho Brand (hỗ trợ giữ lại, xóa bớt hoặc thêm mới file).
     *
     * @param brandId ID của Brand
     * @param documentType Loại tài liệu
     * @param files Danh sách file tải lên mới
     * @param retainedIds Danh sách ID các file muốn giữ lại
     * @param deletedIds Danh sách ID các file muốn xóa
     * @param note Ghi chú về tài liệu
     * @param currentUser user thực hiện hành động
     * @return Danh sách ID của các tài liệu sau khi cập nhật
     * @throws AppException nếu số lượng file vượt quá giới hạn
     */
    @Transactional
    public DocumentUploadResponse updateDocumentDraft(
            UUID brandId,
            String documentType,
            List<MultipartFile> files,
            List<UUID> retainedIds,
            List<UUID> deletedIds,
            String note,
            User currentUser
    ) {
        return handleDocumentUpdate(brandId, documentType, files, retainedIds, deletedIds, note, currentUser);
    }

    private DocumentUploadResponse handleDocumentUpdate(
            UUID brandId,
            String documentType,
            List<MultipartFile> files,
            List<UUID> retainedIds,
            List<UUID> deletedIds,
            String note,
            User currentUser
    ) {
        Brand brand = brandRepository.findById(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));
        // Nếu đang draft thì chỉ owner được upload/update document, khi active thì check bằng permission brand:update
        if (brand.getStatus() == BrandStatus.DRAFT && brand.getOwner().getUserId() != currentUser.getUserId()) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }
        BrandDocumentType docType = BrandDocumentType.valueOf(documentType);
        Optional<BrandDocument> currentDoc = brandDocumentRepository.findByBrandAndDocumentType(brand, docType);

        // Normalize
        List<MultipartFile> newFiles = files == null ? List.of() : files.stream()
                .filter(file -> file != null && !file.isEmpty())
                .toList();
        List<UUID> safeRetainedIds = retainedIds == null ? List.of() : retainedIds;
        List<UUID> safeDeletedIds = deletedIds == null ? List.of() : deletedIds;

        // Kiểm tra vượt số lượng file
        int maxFiles = switch (docType) {
            case BUSINESS_REGISTRATION_CERTIFICATE -> 2;
            case FILM_SCREENING_LICENSE, TRADEMARK_CERTIFICATE -> 1;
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
                brand.getDocuments().remove(oldDoc);
                brandDocumentRepository.delete(oldDoc);
                brandDocumentRepository.flush();
            });
            return new DocumentUploadResponse(List.of());
        }

        // Lưu doc
        BrandDocument doc = currentDoc.orElseGet(() -> BrandDocument.builder()
                .brand(brand)
                .documentType(docType)
                .build()
        );

        if (note != null) {
            doc.setDocumentNote(note.isBlank() ? null : note);
        }

        if (doc.getId() == null) {
            doc = brandDocumentRepository.save(doc);
            brand.getDocuments().add(doc);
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
            String fileUrl = storageService.uploadFile(file, BRAND_DOCS_FOLDER);

            VerificationMedia media = VerificationMedia.builder()
                    .brandDocument(doc)
                    .fileUrl(fileUrl)
                    .fileType(fileType)
                    .build();
            doc.getMediaList().add(media);
            verificationMediaRepository.save(media);
        }

        doc = brandDocumentRepository.save(doc);
        return new DocumentUploadResponse(List.of(doc.getId()));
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
    public BrandResponse submit(UUID brandId, User currentUser) {
        Brand brand = brandRepository.findById(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));
        if (brand.getStatus() != BrandStatus.DRAFT) {
            throw new AppException(ErrorCode.INVALID_STATE);
        }
        if (brand.getOwner().getUserId() != currentUser.getUserId()) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }

        List<BrandDocument> documents = brand.getDocuments();

        if (documents.stream().anyMatch(doc -> doc.getVerificationStatus() != VerificationStatus.DRAFT)) {
            throw new AppException(ErrorCode.INVALID_STATE);
        }
        
        // Tìm và validate primary cinema
        Cinema primaryCinema = cinemaRepository.findByBrand_BrandIdAndIsPrimaryTrue(brandId);
        if (primaryCinema == null || primaryCinema.getStatus() != CinemaStatus.DRAFT) {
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
        List<CinemaDocument> cinemaDocs = cinemaDocumentRepository.findAllByCinema_CinemaId(primaryCinema.getCinemaId());
        cinemaDocs.forEach(doc -> {
            doc.setVerificationStatus(VerificationStatus.PENDING);
            doc.setDocumentNote(null);
        });
        cinemaDocumentRepository.saveAll(cinemaDocs);
        cinemaRepository.save(primaryCinema);

        return BrandResponse.from(savedBrand);
    }

    /**
     * Lấy hồ sơ Brand thuộc về người dùng hiện tại.
     *
     * @param currentUser Người dùng đang thực hiện yêu cầu
     * @return Brand của user, hoặc null nếu chưa có
     */
    @Transactional(readOnly = true)
    public BrandResponse getMyBrand(User currentUser) {
        return brandRepository.findByOwner(currentUser)
                .map(BrandResponse::from)
                .orElse(null);
    }
}
