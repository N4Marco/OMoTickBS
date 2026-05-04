package com.n4marco.omotickbsserver.brand.service;

import com.n4marco.omotickbsserver.brand.dto.*;
import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandDocument;
import com.n4marco.omotickbsserver.brand.entity.BrandDocumentType;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;
import com.n4marco.omotickbsserver.brand.messaging.BrandApprovedEvent;
import com.n4marco.omotickbsserver.brand.messaging.BrandRejectedEvent;
import com.n4marco.omotickbsserver.brand.repository.BrandDocumentRepository;
import com.n4marco.omotickbsserver.brand.repository.BrandRepository;
import com.n4marco.omotickbsserver.cinema.dto.CinemaDocumentDto;
import com.n4marco.omotickbsserver.cinema.dto.CinemaDto;
import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocument;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;
import com.n4marco.omotickbsserver.cinema.repository.CinemaDocumentRepository;
import com.n4marco.omotickbsserver.cinema.repository.CinemaRepository;
import com.n4marco.omotickbsserver.shared.entity.MediaType;
import com.n4marco.omotickbsserver.shared.entity.StatusActionLog;
import com.n4marco.omotickbsserver.shared.entity.VerificationMedia;
import com.n4marco.omotickbsserver.shared.entity.VerificationStatus;
import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.exception.ErrorCode;
import com.n4marco.omotickbsserver.shared.repository.StatusActionLogRepository;
import com.n4marco.omotickbsserver.shared.repository.VerificationMediaRepository;
import com.n4marco.omotickbsserver.shared.util.MediaUtil;
import com.n4marco.omotickbsserver.upload.service.CloudinaryService;
import com.n4marco.omotickbsserver.user.entity.Role;
import com.n4marco.omotickbsserver.user.entity.User;
import com.n4marco.omotickbsserver.user.entity.UserRoleScope;
import com.n4marco.omotickbsserver.user.repository.RoleRepository;
import com.n4marco.omotickbsserver.user.repository.UserRoleScopeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BrandService {

    private static final String BRAND_DOCS_FOLDER  = "brands/documents";
    private static final String BRAND_LOGOS_FOLDER = "brands/logos";

    private final BrandRepository brandRepository;
    private final BrandDocumentRepository brandDocumentRepository;
    private final VerificationMediaRepository verificationMediaRepository;
    private final StatusActionLogRepository statusActionLogRepository;
    private final CinemaRepository cinemaRepository;
    private final CinemaDocumentRepository cinemaDocumentRepository;
    private final RoleRepository roleRepository;
    private final UserRoleScopeRepository userRoleScopeRepository;
    private final CloudinaryService cloudinaryService;
    private final ApplicationEventPublisher eventPublisher;

    // ─── Brand Owner Endpoints ────────────────────────────────────────────────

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
            throw new AppException(ErrorCode.BRAND_NAME_TAKEN,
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
                throw new AppException(ErrorCode.VALIDATION, "Tên thương hiệu không được để trống.");
            }
            if (brand.getStatus() != BrandStatus.ACTIVE) {
                if (brandRepository.existsByNameIgnoreCaseAndStatusAndBrandIdNot(request.name(), BrandStatus.ACTIVE, brandId)) {
                    throw new AppException(ErrorCode.BRAND_NAME_TAKEN,
                            "Tên thương hiệu '" + request.name() + "' đã tồn tại.");
                }
            } else {
                if (brandRepository.existsByNameIgnoreCaseAndBrandIdNot(request.name(), brandId)) {
                    throw new AppException(ErrorCode.BRAND_NAME_TAKEN,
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

        int maxFiles = switch (docType) {
            case BUSINESS_REGISTRATION_CERTIFICATE -> 2;
            case FILM_SCREENING_LICENSE, TRADEMARK_CERTIFICATE -> 1;
        };

        int finalFileCount = keptFileUrls.size() + newFiles.size();
        if (finalFileCount > maxFiles) {
            throw new AppException(ErrorCode.FILE_LIMIT,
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

    /**
     * Gửi hồ sơ phê duyệt.
     */
    @Transactional
    public BrandResponse submitBrand(UUID brandId, User currentUser) {
        Brand brand = findBrandAndVerifyOwner(brandId, currentUser);

        if (brand.getStatus() != BrandStatus.DRAFT) {
            throw new AppException(ErrorCode.BRAND_NOT_DRAFT,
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
                .orElseThrow(() -> new AppException(ErrorCode.BRAND_NOT_FOUND,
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

    // ─── Admin Review Endpoints ───────────────────────────────────────────────

    /**
     * Trả về trang danh sách Brand theo {@code status} (review queue cho Super Admin).
     * Nếu {@code pageable} không có sort, mặc định sắp xếp FIFO theo {@code createdAt ASC}.
     */
    @Transactional(readOnly = true)
    public Page<BrandReviewSummaryResponse> getReviewQueue(BrandStatus status, Pageable pageable) {
        Pageable effective = pageable.getSort().isUnsorted()
                ? PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by("createdAt").ascending())
                : pageable;
        return brandRepository.findAllByStatusWithOwner(status, effective)
                .map(BrandReviewSummaryResponse::from);
    }

    /**
     * Trả về toàn bộ thông tin hồ sơ Brand để Super Admin duyệt:
     * brand info, brand documents (+ file URLs), rạp chính, cinema documents (+ file URLs).
     */
    @Transactional(readOnly = true)
    public BrandReviewDetailResponse getBrandReviewDetail(UUID brandId) {
        Brand brand = brandRepository.findByIdWithOwnerAndDocuments(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.BRAND_NOT_FOUND, "Không tìm thấy brand với id: " + brandId));

        List<BrandDocumentDto> brandDocDtos = mapBrandDocuments(brand.getDocuments());

        Cinema primaryCinema = cinemaRepository.findByBrand_BrandIdAndIsPrimaryTrue(brandId).orElse(null);

        CinemaDto cinemaDto = null;
        List<CinemaDocumentDto> cinemaDocDtos = List.of();

        if (primaryCinema != null) {
            cinemaDto = CinemaDto.from(primaryCinema);
            List<CinemaDocument> cinemaDocs = cinemaDocumentRepository.findAllByCinema_CinemaId(primaryCinema.getCinemaId());
            cinemaDocDtos = mapCinemaDocuments(cinemaDocs);
        }

        return BrandReviewDetailResponse.from(brand, brandDocDtos, cinemaDto, cinemaDocDtos);
    }

    /**
     * Duyệt hồ sơ đăng ký Brand (UC-035, nhánh 4A):
     * <ol>
     *   <li>Verify tất cả {@code brand_documents} → {@code VERIFIED}</li>
     *   <li>Verify {@code cinema_documents} có {@code document_number} → {@code VERIFIED}</li>
     *   <li>Chuyển {@code brands.status} → {@code ACTIVE}</li>
     *   <li>Chuyển {@code cinemas.status} (rạp chính) → {@code ACTIVE}</li>
     *   <li>INSERT {@code user_role_scopes}: owner được gán {@code BRAND_ADMIN} scope cho brand này</li>
     *   <li>Ghi {@code status_action_logs} cho BRAND và CINEMA</li>
     *   <li>Sau khi DB commit, publish {@link BrandApprovedEvent} → RabbitMQ</li>
     * </ol>
     */
    @Transactional
    public BrandApproveResponse approveBrand(UUID brandId, User currentUser) {
        Brand brand = brandRepository.findByIdWithOwnerAndDocuments(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.BRAND_NOT_FOUND, "Không tìm thấy brand: " + brandId));

        if (brand.getStatus() != BrandStatus.PENDING) {
            throw new AppException(ErrorCode.BRAND_NOT_PENDING,
                    "Brand phải ở trạng thái PENDING để có thể duyệt. Trạng thái hiện tại: " + brand.getStatus());
        }

        if (brand.getOwner() == null) {
            throw new AppException(ErrorCode.BRAND_NO_OWNER,
                    "Brand không có owner. Không thể approve brand không có chủ sở hữu.");
        }

        OffsetDateTime now = OffsetDateTime.now();

        // Verify brand documents
        List<BrandDocument> brandDocs = brand.getDocuments();
        brandDocs.forEach(doc -> {
            doc.setVerificationStatus(VerificationStatus.VERIFIED);
            doc.setVerifiedBy(currentUser);
            doc.setVerifiedAt(now);
        });
        brandDocumentRepository.saveAll(brandDocs);

        brand.setStatus(BrandStatus.ACTIVE);
        brandRepository.save(brand);

        // Activate primary cinema + verify its required documents
        Cinema primaryCinema = cinemaRepository.findByBrand_BrandIdAndIsPrimaryTrue(brandId).orElse(null);

        if (primaryCinema != null) {
            List<CinemaDocument> cinemaDocs = cinemaDocumentRepository
                    .findAllByCinema_CinemaIdAndDocumentNumberIsNotNull(primaryCinema.getCinemaId());
            cinemaDocs.forEach(doc -> {
                doc.setVerificationStatus(VerificationStatus.VERIFIED);
                doc.setVerifiedBy(currentUser);
                doc.setVerifiedAt(now);
            });
            cinemaDocumentRepository.saveAll(cinemaDocs);

            CinemaStatus previousCinemaStatus = primaryCinema.getStatus();
            if (previousCinemaStatus != CinemaStatus.PENDING) {
                throw new AppException(ErrorCode.CINEMA_NOT_PENDING,
                        "Rạp chính phải ở trạng thái PENDING để có thể duyệt. Trạng thái hiện tại: "
                                + previousCinemaStatus);
            }

            primaryCinema.setStatus(CinemaStatus.ACTIVE);
            cinemaRepository.save(primaryCinema);

            statusActionLogRepository.save(StatusActionLog.builder()
                    .entityType("CINEMA")
                    .entityId(primaryCinema.getCinemaId())
                    .previousStatus(previousCinemaStatus.name())
                    .nextStatus(CinemaStatus.ACTIVE.name())
                    .actionBy(currentUser)
                    .build());
        }

        // Gán role BRAND_ADMIN cho owner (idempotent)
        Role brandAdminRole = roleRepository.findByRoleName("BRAND_ADMIN")
                .orElseThrow(() -> new IllegalStateException("Không có role nào là BRAND_ADMIN."));

        boolean scopeExists = userRoleScopeRepository
                .existsByUser_UserIdAndRole_RoleNameAndBrand_BrandId(
                        brand.getOwner().getUserId(), "BRAND_ADMIN", brandId);
        if (!scopeExists) {
            UserRoleScope roleScope = new UserRoleScope();
            roleScope.setUser(brand.getOwner());
            roleScope.setRole(brandAdminRole);
            roleScope.setBrand(brand);
            userRoleScopeRepository.save(roleScope);
        }

        statusActionLogRepository.save(StatusActionLog.builder()
                .entityType("BRAND")
                .entityId(brandId)
                .previousStatus(BrandStatus.PENDING.name())
                .nextStatus(BrandStatus.ACTIVE.name())
                .actionBy(currentUser)
                .build());

        eventPublisher.publishEvent(new BrandApprovedEvent(brandId, brand.getOwner().getEmail()));

        return new BrandApproveResponse(brandId, brand.getName(), BrandStatus.ACTIVE,
                "Brand đã được duyệt thành công.");
    }

    /**
     * Từ chối hồ sơ đăng ký Brand (UC-035, nhánh 4B).
     */
    @Transactional
    public BrandRejectResponse rejectBrand(UUID brandId, String reason, User currentUser) {
        if (reason == null || reason.isBlank()) {
            throw new AppException(ErrorCode.REJECT_REASON_REQUIRED,
                    "Lý do từ chối không được để trống.");
        }

        Brand brand = brandRepository.findByIdWithOwnerAndDocuments(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.BRAND_NOT_FOUND, "Không tìm thấy brand: " + brandId));

        if (brand.getStatus() != BrandStatus.PENDING) {
            throw new AppException(ErrorCode.BRAND_NOT_PENDING,
                    "Brand phải ở trạng thái PENDING để có thể từ chối. Trạng thái hiện tại: " + brand.getStatus());
        }

        if (brand.getOwner() == null) {
            throw new AppException(ErrorCode.BRAND_NO_OWNER,
                    "Brand không có owner. Không thể từ chối brand không có chủ sở hữu.");
        }

        OffsetDateTime now = OffsetDateTime.now();

        List<BrandDocument> brandDocs = brand.getDocuments();
        brandDocs.forEach(doc -> {
            doc.setVerificationStatus(VerificationStatus.REJECTED);
            doc.setVerifiedBy(currentUser);
            doc.setVerifiedAt(now);
            doc.setDocumentNote(reason);
        });
        brandDocumentRepository.saveAll(brandDocs);

        statusActionLogRepository.save(StatusActionLog.builder()
                .entityType("BRAND")
                .entityId(brandId)
                .previousStatus(BrandStatus.PENDING.name())
                .nextStatus(BrandStatus.PENDING.name())
                .actionDescription(reason)
                .actionBy(currentUser)
                .build());

        eventPublisher.publishEvent(new BrandRejectedEvent(brandId, brand.getOwner().getEmail(), reason));

        return new BrandRejectResponse(brandId, brand.getName(),
                "Brand đã bị từ chối. Lý do: " + reason);
    }

    // ─── Helpers & Mappers ────────────────────────────────────────────────────

    private Brand findBrandAndVerifyOwner(UUID brandId, User currentUser) {
        Brand brand = brandRepository.findById(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.BRAND_NOT_FOUND,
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
            throw new AppException(ErrorCode.BRAND_FORBIDDEN,
                    "Bạn không có quyền thực hiện hành động này trên brand.");
        }
    }

    private BrandDocumentType parseBrandDocumentType(String value) {
        try {
            return BrandDocumentType.valueOf(value);
        } catch (IllegalArgumentException e) {
            throw new AppException(ErrorCode.INVALID_DOCUMENT_TYPE,
                    "documentType không hợp lệ: " + value);
        }
    }

    private List<MultipartFile> normalizeFiles(List<MultipartFile> files) {
        if (files == null) return List.of();
        return files.stream()
                .filter(file -> file != null && !file.isEmpty())
                .toList();
    }

    private List<String> normalizeExistingFileUrls(List<String> existingFileUrls) {
        if (existingFileUrls == null) return List.of();
        return existingFileUrls.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(url -> !url.isBlank())
                .collect(Collectors.collectingAndThen(
                        Collectors.toCollection(LinkedHashSet::new),
                        ArrayList::new));
    }

    private void validateKeptFileUrls(BrandDocument currentDoc, List<String> keptFileUrls) {
        if (keptFileUrls.isEmpty()) return;
        if (currentDoc == null) {
            throw new AppException(ErrorCode.INVALID_EXISTING_FILE,
                    "existingFileUrls chứa file không thuộc document hiện tại.");
        }

        Set<String> currentUrls = currentDoc.getMediaList().stream()
                .map(VerificationMedia::getFileUrl)
                .collect(Collectors.toSet());

        boolean hasForeignUrl = keptFileUrls.stream().anyMatch(url -> !currentUrls.contains(url));
        if (hasForeignUrl) {
            throw new AppException(ErrorCode.INVALID_EXISTING_FILE,
                    "existingFileUrls chứa file không thuộc document hiện tại.");
        }
    }

    private List<BrandDocumentDto> mapBrandDocuments(List<BrandDocument> docs) {
        if (docs.isEmpty()) return List.of();

        List<UUID> docIds = docs.stream().map(BrandDocument::getId).toList();
        Map<UUID, List<String>> mediaByDocId = verificationMediaRepository
                .findAllByBrandDocument_IdIn(docIds)
                .stream()
                .collect(Collectors.groupingBy(
                        m -> m.getBrandDocument().getId(),
                        Collectors.mapping(VerificationMedia::getFileUrl, Collectors.toList())));

        return docs.stream()
                .map(doc -> BrandDocumentDto.from(doc, mediaByDocId.getOrDefault(doc.getId(), List.of())))
                .toList();
    }

    private List<CinemaDocumentDto> mapCinemaDocuments(List<CinemaDocument> docs) {
        if (docs.isEmpty()) return List.of();

        List<UUID> docIds = docs.stream().map(CinemaDocument::getId).toList();
        Map<UUID, List<String>> mediaByDocId = verificationMediaRepository
                .findAllByCinemaDocument_IdIn(docIds)
                .stream()
                .collect(Collectors.groupingBy(
                        m -> m.getCinemaDocument().getId(),
                        Collectors.mapping(VerificationMedia::getFileUrl, Collectors.toList())));

        return docs.stream()
                .map(doc -> CinemaDocumentDto.from(doc, mediaByDocId.getOrDefault(doc.getId(), List.of())))
                .toList();
    }
}
