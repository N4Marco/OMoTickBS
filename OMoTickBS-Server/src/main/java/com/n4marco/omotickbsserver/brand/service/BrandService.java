package com.n4marco.omotickbsserver.brand.service;

import com.n4marco.omotickbsserver.brand.dto.BrandResponse;
import com.n4marco.omotickbsserver.brand.dto.CheckNameResponse;
import com.n4marco.omotickbsserver.brand.dto.CreateBrandRequest;
import com.n4marco.omotickbsserver.brand.dto.DocumentUploadResponse;
import com.n4marco.omotickbsserver.brand.dto.UpdateBrandRequest;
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
import com.n4marco.omotickbsserver.upload.service.CloudinaryService;
import com.n4marco.omotickbsserver.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BrandService {

    private static final String BRAND_DOCS_FOLDER   = "brands/documents";
    private static final String BRAND_LOGOS_FOLDER  = "brands/logos";

    private final BrandRepository brandRepository;
    private final BrandDocumentRepository brandDocumentRepository;
    private final VerificationMediaRepository verificationMediaRepository;
    private final CloudinaryService cloudinaryService;

    // ─── Check trùng tên Brand ────────────────────────────────────────────

    public CheckNameResponse checkName(String name) {
        return new CheckNameResponse(brandRepository.existsByNameIgnoreCase(name));
    }

    // ─── Lưu draft sau từng bước ────────────────────────────────────────────────

    /**
     * Lưu thông tin cơ bản brand. owner_id = người gọi API.
     * Mọi user đã xác thực đều có thể tạo draft.
     */
    @Transactional
    public BrandResponse createDraft(CreateBrandRequest request, User currentUser) {
        if (brandRepository.existsByNameIgnoreCase(request.name())) {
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

    // ─── Đăng giấy tờ pháp lý ──────────────────────────────────

    /**
     * Upload giấy tờ pháp lý. Một documentType có thể có nhiều file (nhiều mặt).
     * files[i] ↔ documentTypes[i] (cùng độ dài, documentType có thể lặp lại).
     * Chỉ chấp nhận ảnh (image/*) và PDF.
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

            // Validate: chỉ chấp nhận ảnh và PDF
            MediaType fileType = resolveMediaType(file.getOriginalFilename(), file.getContentType());

            // Upload file lên Cloudinary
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
     * Chuyển trạng thái DRAFT → PENDING (hoặc ACTIVE nếu SUPER_ADMIN).
     * Bắt buộc brand đang ở DRAFT.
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

    // ─── Lấy thông tin brand ────────────────────────────────────────────────

    /**
     * Trả về thông tin brand.
     */
    public BrandResponse getBrandById(UUID brandId, User currentUser) {
        Brand brand = findBrandAndVerifyOwner(brandId, currentUser);
        return BrandResponse.from(brand);
    }

    // ─── Cập nhật thông tin brand ────────────────────────────────────────────

    /**
     * Cập nhật thông tin brand (partial update — chỉ field nào có giá trị mới được cập nhật).
     * Logo được upload qua multipart; nếu null thì giữ nguyên logo cũ.
     * Nếu đổi tên, kiểm tra trùng tên với brand khác.
     */
    @Transactional
    public BrandResponse updateBrand(UUID brandId, UpdateBrandRequest request,
                                     MultipartFile logoFile, User currentUser) {
        Brand brand = findBrandAndVerifyOwner(brandId, currentUser);

        if (request.name() != null) {
            if (request.name().isBlank()) {
                throw AppException.badRequest("ERR_VALIDATION", "Tên thương hiệu không được để trống.");
            }
            boolean nameTaken = brandRepository.existsByNameIgnoreCaseAndBrandIdNot(request.name(), brandId);
            if (nameTaken) {
                throw AppException.conflict("ERR_BRAND_NAME_TAKEN",
                        "Tên thương hiệu '" + request.name() + "' đã tồn tại.");
            }
            brand.setName(request.name());
        }

        if (logoFile != null && !logoFile.isEmpty()) {
            String logoUrl = cloudinaryService.uploadFile(logoFile, BRAND_LOGOS_FOLDER);
            brand.setLogoUrl(logoUrl);
        }

        if (request.description() != null) {
            brand.setDescription(request.description());
        }

        return BrandResponse.from(brandRepository.save(brand));
    }

    // ─── Các hàm tiện ích ──────────────────────────────────────────────────────────────

    private Brand findBrandAndVerifyOwner(UUID brandId, User currentUser) {
        Brand brand = brandRepository.findById(brandId)
                .orElseThrow(() -> AppException.notFound("ERR_BRAND_NOT_FOUND",
                        "Không tìm thấy brand với id: " + brandId));

        boolean isOwner = brand.getOwner() != null
                && brand.getOwner().getUserId().equals(currentUser.getUserId());
        boolean isSuperAdmin = currentUser.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN"));

        if (!isOwner && !isSuperAdmin) {
            throw AppException.forbidden("ERR_BRAND_FORBIDDEN",
                    "Bạn không có quyền thực hiện hành động này trên brand.");
        }

        return brand;
    }

    private BrandDocumentType parseBrandDocumentType(String value) {
        try {
            return BrandDocumentType.valueOf(value);
        } catch (IllegalArgumentException e) {
            throw AppException.badRequest("ERR_INVALID_DOCUMENT_TYPE",
                    "documentType không hợp lệ: " + value);
        }
    }

    /**
     * Xác định MediaType từ MIME type.
     * Chỉ chấp nhận ảnh (image/*) và PDF. Các định dạng khác bị từ chối.
     */
    private MediaType resolveMediaType(String originalFilename, String contentType) {
        if (contentType != null) {
            if (contentType.startsWith("image/")) return MediaType.IMAGE;
            if (contentType.equals("application/pdf")) return MediaType.PDF;
        }
        // Fallback: kiểm tra đuôi file
        if (originalFilename != null) {
            String lower = originalFilename.toLowerCase();
            if (lower.endsWith(".pdf")) return MediaType.PDF;
            if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")
                    || lower.endsWith(".png") || lower.endsWith(".webp")
                    || lower.endsWith(".gif") || lower.endsWith(".bmp")) return MediaType.IMAGE;
        }
        throw AppException.badRequest("ERR_UNSUPPORTED_FILE_TYPE",
                "Định dạng file không được hỗ trợ. Chỉ chấp nhận ảnh (JPG, PNG, ...) và PDF.");
    }
}
