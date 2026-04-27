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
     * Upload tài liệu pháp lý.
     */
    @Transactional
    public DocumentUploadResponse uploadDocuments(
            UUID brandId,
            List<MultipartFile> files,
            List<String> documentTypes,
            Map<String, String> notes,
            User currentUser) {

        Brand brand = findBrandAndVerifyOwner(brandId, currentUser);

        // Cache BrandDocument đã lưu trong transaction này để tránh tạo trùng
        Map<BrandDocumentType, BrandDocument> docCache = new HashMap<>();
        List<UUID> savedDocumentIds = new ArrayList<>();

        for (int i = 0; i < files.size(); i++) {
            MultipartFile file = files.get(i);
            BrandDocumentType docType = parseBrandDocumentType(documentTypes.get(i));
            MediaType fileType = MediaUtil.resolveMediaType(file.getOriginalFilename(), file.getContentType());
            String fileUrl = cloudinaryService.uploadFile(file, BRAND_DOCS_FOLDER);

            // Tìm hoặc tạo BrandDocument cho (brand, documentType)
            BrandDocument doc = docCache.computeIfAbsent(docType, type ->
                    brandDocumentRepository
                            .findByBrandAndDocumentType(brand, type)
                            .orElseGet(() -> BrandDocument.builder()
                                    .brand(brand)
                                    .documentType(type)
                                    .build()));

            // Ghi note một lần per documentType (từ map notes)
            if (notes != null) {
                String note = notes.get(docType.name());
                if (note != null && !note.isBlank()) {
                    doc.setDocumentNote(note);
                }
            }
            doc = brandDocumentRepository.save(doc);
            docCache.put(docType, doc); // cập nhật cache với entity đã persist

            // Lưu VerificationMedia
            VerificationMedia media = VerificationMedia.builder()
                    .brandDocument(doc)
                    .fileUrl(fileUrl)
                    .fileType(fileType)
                    .build();
            verificationMediaRepository.save(media);

            if (!savedDocumentIds.contains(doc.getId())) {
                savedDocumentIds.add(doc.getId());
            }
        }

        return new DocumentUploadResponse(savedDocumentIds);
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
