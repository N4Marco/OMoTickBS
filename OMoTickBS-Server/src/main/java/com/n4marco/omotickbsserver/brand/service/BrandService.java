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
import com.n4marco.omotickbsserver.shared.repository.VerificationMediaRepository;
import com.n4marco.omotickbsserver.shared.util.MediaUtil;
import com.n4marco.omotickbsserver.upload.service.CloudinaryService;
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

@Service
@RequiredArgsConstructor
public class BrandService {

    private static final String BRAND_DOCS_FOLDER   = "brands/documents";
    private static final String BRAND_LOGOS_FOLDER  = "brands/logos";

    private final BrandRepository brandRepository;
    private final BrandDocumentRepository brandDocumentRepository;
    private final VerificationMediaRepository verificationMediaRepository;
    private final CloudinaryService cloudinaryService;

    /**
     * Kiểm tra tên brand có bị trùng lặp trong hệ thống hay không.
     */
    public CheckNameResponse checkName(String name, UUID brandId) {
        boolean exists;
        if (brandId != null) {
            Brand brand = brandRepository.findById(brandId).orElse(null);
            if (brand != null && brand.getStatus() != BrandStatus.ACTIVE) {
                exists = brandRepository.existsByNameIgnoreCaseAndStatusAndBrandIdNot(name, BrandStatus.ACTIVE, brandId);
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
            throw AppException.conflict("ERR_BRAND_NAME_TAKEN",
                    "Tên thương hiệu '" + request.name() + "' đã tồn tại.");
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
                throw AppException.badRequest("ERR_VALIDATION", "Tên thương hiệu không được để trống.");
            }
            if (brand.getStatus() != BrandStatus.ACTIVE) {
                if (brandRepository.existsByNameIgnoreCaseAndStatusAndBrandIdNot(request.name(), BrandStatus.ACTIVE, brandId)) {
                    throw AppException.conflict("ERR_BRAND_NAME_TAKEN",
                            "Tên thương hiệu '" + request.name() + "' đã tồn tại.");
                }
            } else {
                if (brandRepository.existsByNameIgnoreCaseAndBrandIdNot(request.name(), brandId)) {
                    throw AppException.conflict("ERR_BRAND_NAME_TAKEN",
                            "Tên thương hiệu '" + request.name() + "' đã tồn tại.");
                }
            }
            brand.setName(request.name());
        }

        if (logoFile != null && !logoFile.isEmpty()) {
            String logoUrl = cloudinaryService.uploadFile(logoFile, BRAND_LOGOS_FOLDER);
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
     * Request là trạng thái cuối của document type đó:
     * existingFileUrls là các file cũ còn giữ, files là các file mới thêm.
     */
    @Transactional
    public DocumentUploadResponse uploadDocument(
            UUID brandId,
            String documentType,
            List<MultipartFile> files,
            List<String> existingFileUrls,
            String note,
            User currentUser) {

        Brand brand = findBrandAndVerifyOwner(brandId, currentUser);
        BrandDocumentType docType = parseBrandDocumentType(documentType);
        Optional<BrandDocument> currentDoc = brandDocumentRepository.findByBrandAndDocumentType(brand, docType);
        List<MultipartFile> newFiles = normalizeFiles(files);
        List<String> keptFileUrls = normalizeExistingFileUrls(existingFileUrls);
        validateKeptFileUrls(currentDoc.orElse(null), keptFileUrls);

        // Kiểm tra số lượng file giới hạn cho từng loại
        int maxFiles = switch (docType) {
            case BUSINESS_REGISTRATION_CERTIFICATE -> 2;
            case FILM_SCREENING_LICENSE, TRADEMARK_CERTIFICATE -> 1;
        };

        int finalFileCount = keptFileUrls.size() + newFiles.size();
        if (finalFileCount > maxFiles) {
            throw AppException.badRequest("ERR_FILE_LIMIT",
                    "Loại tài liệu " + docType + " chỉ cho phép tối đa " + maxFiles + " file.");
        }

        if (finalFileCount == 0) {
            currentDoc.ifPresent(oldDoc -> {
                brand.getDocuments().remove(oldDoc);
                brandDocumentRepository.delete(oldDoc);
                brandDocumentRepository.flush();
            });
            return new DocumentUploadResponse(List.of());
        }

        BrandDocument doc = currentDoc.orElseGet(() -> BrandDocument.builder()
                .brand(brand)
                .documentType(docType)
                .build());

        if (note != null) {
            doc.setDocumentNote(note.isBlank() ? null : note);
        }

        if (doc.getId() == null) {
            doc = brandDocumentRepository.save(doc);
            brand.getDocuments().add(doc);
        }

        doc.getMediaList().removeIf(media -> !keptFileUrls.contains(media.getFileUrl()));

        for (MultipartFile file : newFiles) {
            MediaType fileType = MediaUtil.resolveMediaType(file.getOriginalFilename(), file.getContentType());
            String fileUrl = cloudinaryService.uploadFile(file, BRAND_DOCS_FOLDER);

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

    private List<MultipartFile> normalizeFiles(List<MultipartFile> files) {
        if (files == null) {
            return List.of();
        }
        return files.stream()
                .filter(file -> file != null && !file.isEmpty())
                .toList();
    }

    private List<String> normalizeExistingFileUrls(List<String> existingFileUrls) {
        if (existingFileUrls == null) {
            return List.of();
        }
        return existingFileUrls.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(url -> !url.isBlank())
                .collect(java.util.stream.Collectors.collectingAndThen(
                        java.util.stream.Collectors.toCollection(LinkedHashSet::new),
                        ArrayList::new));
    }

    private void validateKeptFileUrls(BrandDocument currentDoc, List<String> keptFileUrls) {
        if (keptFileUrls.isEmpty()) {
            return;
        }
        if (currentDoc == null) {
            throw AppException.badRequest("ERR_INVALID_EXISTING_FILE",
                    "existingFileUrls chứa file không thuộc document hiện tại.");
        }

        Set<String> currentUrls = currentDoc.getMediaList().stream()
                .map(VerificationMedia::getFileUrl)
                .collect(java.util.stream.Collectors.toSet());

        boolean hasForeignUrl = keptFileUrls.stream().anyMatch(url -> !currentUrls.contains(url));
        if (hasForeignUrl) {
            throw AppException.badRequest("ERR_INVALID_EXISTING_FILE",
                    "existingFileUrls chứa file không thuộc document hiện tại.");
        }
    }

    // ─── Submit Brand reg ─────────────────────────────────────

    /**
     * Gửi hồ sơ phê duyệt.
     */
    @Transactional
    public BrandResponse submitBrand(UUID brandId, User currentUser) {
        Brand brand = findBrandAndVerifyOwner(brandId, currentUser);

        if (brand.getStatus() != BrandStatus.DRAFT) {
            throw AppException.badRequest("ERR_BRAND_NOT_DRAFT",
                    "Chỉ có thể submit brand đang ở trạng thái DRAFT.");
        }

        boolean isSuperAdmin = currentUser.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN"));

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
                .orElseThrow(() -> AppException.notFound("ERR_BRAND_NOT_FOUND",
                        "Không tìm thấy brand với id: " + brandId));

        verifyOwner(brand, currentUser);
        return BrandResponse.from(brand);
    }

    /**
     * Lấy danh sách hồ sơ Brand rút gọn của tôi (có phân trang và lọc).
     */
    @Transactional(readOnly = true)
    public Page<BrandSummaryResponse> getMyBrands(User currentUser, BrandStatus status, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        if (status != null) {
            return brandRepository.findMyBrandsByStatusWithPagination(currentUser, status, pageable)
                    .map(BrandSummaryResponse::from);
        }
        return brandRepository.findMyBrandsWithPagination(currentUser, pageable)
                .map(BrandSummaryResponse::from);
    }

    // ─── Helpers & Mappers ──────────────────────────────────────────────────

    private Brand findBrandAndVerifyOwner(UUID brandId, User currentUser) {
        Brand brand = brandRepository.findById(brandId)
                .orElseThrow(() -> AppException.notFound("ERR_BRAND_NOT_FOUND",
                        "Không tìm thấy brand với id: " + brandId));

        verifyOwner(brand, currentUser);
        return brand;
    }

    private void verifyOwner(Brand brand, User currentUser) {
        boolean isOwner = brand.getOwner() != null
                && brand.getOwner().getUserId().equals(currentUser.getUserId());
        boolean isSuperAdmin = currentUser.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN"));

        if (!isOwner && !isSuperAdmin) {
            throw AppException.forbidden("ERR_BRAND_FORBIDDEN",
                    "Bạn không có quyền thực hiện hành động này trên brand.");
        }
    }

    private BrandDocumentType parseBrandDocumentType(String value) {
        try {
            return BrandDocumentType.valueOf(value);
        } catch (IllegalArgumentException e) {
            throw AppException.badRequest("ERR_INVALID_DOCUMENT_TYPE",
                    "documentType không hợp lệ: " + value);
        }
    }
}
