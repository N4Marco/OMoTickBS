package com.n4marco.omotickbsserver.brand.service;

import com.n4marco.omotickbsserver.brand.dto.*;
import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandDocument;
import com.n4marco.omotickbsserver.brand.entity.BrandDocumentType;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;
import com.n4marco.omotickbsserver.brand.repository.BrandDocumentRepository;
import com.n4marco.omotickbsserver.brand.repository.BrandRepository;
import com.n4marco.omotickbsserver.shared.entity.MediaType;
import com.n4marco.omotickbsserver.shared.entity.VerificationMedia;
import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.exception.ErrorCode;
import com.n4marco.omotickbsserver.shared.repository.VerificationMediaRepository;
import com.n4marco.omotickbsserver.shared.util.MediaUtil;
import com.n4marco.omotickbsserver.shared.service.StorageService;
import com.n4marco.omotickbsserver.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BrandKybService {

    private static final String BRAND_DOCS_FOLDER  = "brands/documents";
    private static final String BRAND_LOGOS_FOLDER = "brands/logos";

    private final BrandRepository brandRepository;
    private final BrandDocumentRepository brandDocumentRepository;
    private final VerificationMediaRepository verificationMediaRepository;

    private final StorageService storageService;

    /**
     * Kiểm tra tên brand bị trùng trong danh sách các brand đang active.
     * brandId null có nghĩa là chưa tạo draft, nếu có thì đang là draft.
     */
    public CheckNameResponse checkName(String name, UUID brandId) {
        boolean exists;
        if (brandId != null) {
            Brand brand = brandRepository.findById(brandId).orElse(null);
            if (brand != null && brand.getStatus() != BrandStatus.ACTIVE) {
                exists = brandRepository.existsByNameIgnoreCaseAndStatusAndBrandIdNot(
                        name, BrandStatus.ACTIVE, brandId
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
     */
    @Transactional
    public BrandResponse createDraft(CreateBrandRequest request, User currentUser) {
        if (brandRepository.existsByNameIgnoreCaseAndStatus(request.name(), BrandStatus.ACTIVE)) {
            throw new AppException(ErrorCode.BRAND_NAME_TAKEN);
        }

        Brand brand = Brand.builder()
                .name(request.name())
                .logoUrl(request.logoUrl())
                .description(request.description())
                .owner(currentUser)
                .build();

        return BrandResponse.from(brandRepository.save(brand));
    }

    /**
     * Cập nhật thông tin cơ bản.
     */
    @Transactional
    public BrandResponse updateBrand(UUID brandId, UpdateBrandRequest request,
                                     MultipartFile logoFile, User currentUser) {
        Brand brand = findBrandAndVerifyOwner(brandId, currentUser);

        if (request.name() != null) {
            if (request.name().isBlank()) {
                throw new AppException(ErrorCode.VALIDATION);
            }
            if (brand.getStatus() != BrandStatus.ACTIVE) {
                if (brandRepository.existsByNameIgnoreCaseAndStatusAndBrandIdNot(
                        request.name(), BrandStatus.ACTIVE, brandId)
                ) {
                    throw new AppException(ErrorCode.BRAND_NAME_TAKEN);
                }
            } else {
                if (brandRepository.existsByNameIgnoreCaseAndBrandIdNot(request.name(), brandId)) {
                    throw new AppException(ErrorCode.BRAND_NAME_TAKEN);
                }
            }
            brand.setName(request.name());
        }

        if (logoFile != null && !logoFile.isEmpty()) {
            String logoUrl = storageService.uploadFile(logoFile, BRAND_LOGOS_FOLDER);
            brand.setLogoUrl(logoUrl);
        } else if (Boolean.TRUE.equals(request.removeLogo())) {
            brand.setLogoUrl(null);
        }

        if (request.description() != null) {
            brand.setDescription(request.description());
        }

        return BrandResponse.from(brandRepository.save(brand));
    }

    /**
     * Cập nhật tài liệu pháp lý cho một loại tài liệu cụ thể.
     */
    @Transactional
    public DocumentUploadResponse uploadDocument(
            UUID brandId,
            String documentType,
            List<MultipartFile> files,
            List<UUID> retainedIds,
            List<UUID> deletedIds,
            String note,
            User currentUser) {

        Brand brand = findBrandAndVerifyOwner(brandId, currentUser);
        BrandDocumentType docType = parseBrandDocumentType(documentType);
        Optional<BrandDocument> currentDoc = brandDocumentRepository.findByBrandAndDocumentType(
                brand, docType
        );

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
        doc.getMediaList().removeIf(
                media -> !safeRetainedIds.contains(media.getId())
        );

        // Upload files trong Multipart
        for (MultipartFile file : newFiles) {
            MediaType fileType = MediaUtil.resolveMediaType(
                    file.getOriginalFilename(), file.getContentType()
            );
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
     * Gửi hồ sơ phê duyệt.
     */
    @Transactional
    public BrandResponse submitBrand(UUID brandId, User currentUser) {
        Brand brand = findBrandAndVerifyOwner(brandId, currentUser);

        if (brand.getStatus() != BrandStatus.DRAFT) {
            throw new AppException(ErrorCode.BRAND_NOT_DRAFT);
        }

        boolean isSuperAdmin = currentUser.getAuthorities().stream()
                .anyMatch(a -> Objects.equals(
                        a.getAuthority(), "ROLE_SUPER_ADMIN")
                );

        brand.setStatus(isSuperAdmin ? BrandStatus.ACTIVE : BrandStatus.PENDING);
        brand.setSubmittedAt(OffsetDateTime.now());

        return BrandResponse.from(brandRepository.save(brand));
    }

    /**
     * Lấy chi tiết hồ sơ Brand.
     */
    @Transactional(readOnly = true)
    public BrandResponse getBrandById(UUID brandId, User currentUser) {
        Brand brand = brandRepository.findByIdWithOwnerAndDocuments(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.BRAND_NOT_FOUND));

        verifyOwner(brand, currentUser);
        return BrandResponse.from(brand);
    }

    /**
     * Lấy danh sách hồ sơ Brand rút gọn của tôi (có phân trang và lọc).
     */
    @Transactional(readOnly = true)
    public Page<BrandSummaryResponse> getMyBrands(
            User currentUser, BrandStatus status, int page, int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        if (status != null) {
            return brandRepository.findMyBrandsByStatusWithPagination(currentUser, status, pageable)
                    .map(BrandSummaryResponse::from
            );
        }
        return brandRepository.findMyBrandsWithPagination(currentUser, pageable)
                .map(BrandSummaryResponse::from
        );
    }

    // ─── Helpers & Mappers ────────────────────────────────────────────────────

    private Brand findBrandAndVerifyOwner(UUID brandId, User currentUser) {
        Brand brand = brandRepository.findById(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.BRAND_NOT_FOUND));

        verifyOwner(brand, currentUser);
        return brand;
    }

    private void verifyOwner(Brand brand, User currentUser) {
        boolean isOwner = brand.getOwner() != null
                && brand.getOwner().getUserId().equals(currentUser.getUserId());
        boolean isSuperAdmin = currentUser.getAuthorities().stream()
                .anyMatch(a -> Objects.equals(a.getAuthority(), "ROLE_SUPER_ADMIN"));

        if (!isOwner && !isSuperAdmin) {
            throw new AppException(ErrorCode.BRAND_FORBIDDEN);
        }
    }

    private BrandDocumentType parseBrandDocumentType(String value) {
        try {
            return BrandDocumentType.valueOf(value);
        } catch (IllegalArgumentException e) {
            throw new AppException(ErrorCode.INVALID_DOCUMENT_TYPE);
        }
    }
}
