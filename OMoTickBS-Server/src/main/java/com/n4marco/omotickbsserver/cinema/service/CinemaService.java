package com.n4marco.omotickbsserver.cinema.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.n4marco.omotickbsserver.brand.dto.DocumentUploadResponse;
import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;
import com.n4marco.omotickbsserver.brand.repository.BrandRepository;
import com.n4marco.omotickbsserver.cinema.dto.CinemaDocumentDto;
import com.n4marco.omotickbsserver.cinema.dto.CinemaKybApproveResponse;
import com.n4marco.omotickbsserver.cinema.dto.CinemaKybDetailResponse;
import com.n4marco.omotickbsserver.cinema.dto.CinemaKybRejectResponse;
import com.n4marco.omotickbsserver.cinema.dto.CinemaKybSummaryResponse;
import com.n4marco.omotickbsserver.cinema.dto.CinemaResponse;
import com.n4marco.omotickbsserver.cinema.dto.CreateCinemaRequest;
import com.n4marco.omotickbsserver.cinema.dto.CreateCinemaResponse;
import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocument;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocumentType;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;
import com.n4marco.omotickbsserver.cinema.messaging.CinemaKybApprovedEvent;
import com.n4marco.omotickbsserver.cinema.messaging.CinemaKybRejectedEvent;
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
import com.n4marco.omotickbsserver.upload.service.CloudinaryService;
import com.n4marco.omotickbsserver.mapping.service.MapboxService;
import com.n4marco.omotickbsserver.user.entity.User;
import com.n4marco.omotickbsserver.user.repository.UserRoleScopeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.OffsetDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Xử lý nghiệp vụ tạo chi nhánh rạp kèm hồ sơ KYB (UC-023)
 * và duyệt hồ sơ KYB Cinema dành cho Super Admin (UC-032, BE-029).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CinemaService {

    private static final String CINEMA_DOCS_FOLDER              = "cinemas/documents";
    private static final String PUBLIC_CINEMAS_CACHE_KEY        = "public_cinemas:all";
    private static final long   PUBLIC_CINEMAS_CACHE_TTL_MINUTES = 5L;
    private static final double EARTH_RADIUS_KM                = 6371.0d;

    private final CinemaRepository cinemaRepository;
    private final CinemaDocumentRepository cinemaDocumentRepository;
    private final VerificationMediaRepository verificationMediaRepository;
    private final StatusActionLogRepository statusActionLogRepository;
    private final UserRoleScopeRepository userRoleScopeRepository;
    private final CloudinaryService cloudinaryService;
    private final MapboxService mapboxService;
    private final BrandRepository brandRepository;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * Tạo chi nhánh rạp mới cho brand.
     *
     * <p>Luồng hoạt động:
     * <ol>
     *   <li>Tải brand, kiểm tra tồn tại.</li>
     *   <li>Xác thực quyền: chủ brand (onboarding DRAFT) hoặc BRAND_ADMIN có scope.</li>
     *   <li>Xác định is_primary: true nếu chưa có rạp nào cho brand này.</li>
     *   <li>Lưu Cinema với status = DRAFT.</li>
     * </ol>
     *
     * @param brandId       ID của brand
     * @param request       thông tin cơ bản của rạp
     * @param currentUser   người dùng hiện tại
     * @return thông tin rạp vừa tạo
     */
    @Transactional
    public CreateCinemaResponse createDraft(
            UUID brandId,
            CreateCinemaRequest request,
            User currentUser) {

        // 1. Tải brand
        Brand brand = brandRepository.findById(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.BRAND_NOT_FOUND,
                        "Không tìm thấy brand với ID: " + brandId));

        // 2. Kiểm tra quyền: chủ brand (flow onboarding DRAFT) hoặc BRAND_ADMIN scoped
        boolean isOwner = brand.getOwner() != null
                && brand.getOwner().getUserId().equals(currentUser.getUserId());
        boolean isBrandAdmin = userRoleScopeRepository
                .existsByUser_UserIdAndRole_RoleNameAndBrand_BrandId(
                        currentUser.getUserId(), "BRAND_ADMIN", brandId);

        if (!isOwner && !isBrandAdmin) {
            throw new AppException(ErrorCode.FORBIDDEN,
                    "Bạn không có quyền thêm rạp cho brand này.");
        }

        // 3. Kiểm tra trạng thái brand: Không cho phép thêm rạp khi brand đang chờ duyệt hoặc bị khóa
        if (brand.getStatus() == BrandStatus.PENDING) {
            throw new AppException(ErrorCode.BRAND_PENDING_REVIEW,
                    "Thương hiệu đang trong quá trình chờ duyệt, không thể thêm rạp mới.");
        }

        // 4. Rạp đầu tiên của brand → is_primary = true
        boolean isPrimary = !cinemaRepository.existsByBrand_BrandId(brandId);

        // 5. Tạo cinema với status DRAFT — sẽ chuyển sang PENDING khi submit form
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

        return new CreateCinemaResponse(
                cinema.getCinemaId(),
                cinema.getName(),
                cinema.getStatus(),
                cinema.isPrimary());
    }

    /**
     * Upload giấy tờ pháp lý. Một documentType có thể có nhiều file (nhiều mặt).
     * files[i] ↔ documentTypes[i] (cùng độ dài, documentType có thể lặp lại).
     * Chỉ chấp nhận ảnh (image/*) và PDF.
     */
    @Transactional
    public DocumentUploadResponse uploadDocuments(
            UUID cinemaId,
            List<MultipartFile> files,
            List<String> documentTypes,
            Map<String, String> notes,
            User currentUser) {

        // Validate: files và documentTypes không được null và phải cùng độ dài
        if (files == null || documentTypes == null) {
            throw new AppException(ErrorCode.INVALID_UPLOAD_REQUEST,
                    "Danh sách files và documentTypes không được null.");
        }
        if (files.size() != documentTypes.size()) {
            throw new AppException(ErrorCode.FILES_TYPES_SIZE_MISMATCH,
                    "Số lượng files (" + files.size() + ") và documentTypes (" + documentTypes.size() + ") phải bằng nhau.");
        }

        Cinema cinema = findCinemaAndVerifyOwner(cinemaId, currentUser);

        // Cache CinemaDocument đã lưu trong transaction này để tránh tạo trùng
        Map<CinemaDocumentType, CinemaDocument> docCache = new HashMap<>();
        LinkedHashSet<UUID> savedDocumentIds = new LinkedHashSet<>();

        for (int i = 0; i < files.size(); i++) {
            MultipartFile file = files.get(i);
            CinemaDocumentType docType = parseCinemaDocumentType(documentTypes.get(i));

            // Validate: chỉ chấp nhận ảnh và PDF
            MediaType fileType = resolveMediaType(file.getOriginalFilename(), file.getContentType());

            // Upload file lên Cloudinary
            String fileUrl = cloudinaryService.uploadFile(file, CINEMA_DOCS_FOLDER);

            // Tìm hoặc tạo CinemaDocument cho (cinema, documentType)
            CinemaDocument doc = docCache.computeIfAbsent(docType, type ->
                    cinemaDocumentRepository
                            .findByCinemaAndDocumentType(cinema, type)
                            .orElseGet(() -> CinemaDocument.builder()
                                    .cinema(cinema)
                                    .documentType(type)
                                    .build()));

            // Ghi note một lần per documentType (từ map notes)
            if (notes != null) {
                String note = notes.get(docType.name());
                if (note != null && !note.isBlank()) {
                    doc.setDocumentNote(note);
                }
            }
            doc = cinemaDocumentRepository.save(doc);
            docCache.put(docType, doc); // cập nhật cache với entity đã persist

            // Lưu VerificationMedia
            VerificationMedia media = VerificationMedia.builder()
                    .cinemaDocument(doc)
                    .fileUrl(fileUrl)
                    .fileType(fileType)
                    .build();
            verificationMediaRepository.save(media);

            savedDocumentIds.add(doc.getId());
        }

        return new DocumentUploadResponse(new ArrayList<>(savedDocumentIds));
    }

    // ─── Query Cinema ──────────────────────────────────────────

    /**
     * Trả về danh sách rạp thuộc brand.
     * Chỉ chủ brand (owner), BRAND_ADMIN có scope, hoặc SUPER_ADMIN mới được xem.
     *
     * @param brandId     ID của brand
     * @param status      lọc theo trạng thái (null = không lọc)
     * @param currentUser người dùng hiện tại
     */
    @Transactional(readOnly = true)
    public List<CinemaResponse> getCinemasByBrand(
            UUID brandId,
            CinemaStatus status,
            User currentUser) {

        Brand brand = brandRepository.findById(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.BRAND_NOT_FOUND,
                        "Không tìm thấy brand với ID: " + brandId));

        boolean isOwner = brand.getOwner() != null
                && brand.getOwner().getUserId().equals(currentUser.getUserId());
        boolean isBrandAdmin = userRoleScopeRepository
                .existsByUser_UserIdAndRole_RoleNameAndBrand_BrandId(
                        currentUser.getUserId(), "BRAND_ADMIN", brandId);
        boolean isSuperAdmin = currentUser.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN"));

        if (!isOwner && !isBrandAdmin && !isSuperAdmin) {
            throw new AppException(ErrorCode.FORBIDDEN,
                    "Bạn không có quyền xem danh sách rạp của brand này.");
        }

        List<Cinema> cinemas = (status != null)
                ? cinemaRepository.findAllByBrand_BrandIdAndStatus(brandId, status)
                : cinemaRepository.findAllByBrand_BrandId(brandId);

        return cinemas.stream().map(CinemaResponse::from).toList();
    }

    /**
     * Trả về chi tiết 1 cinema theo ID (public).
     * Chỉ trả về cinema ở trạng thái ACTIVE để tránh lộ dữ liệu onboarding nội bộ.
     * Các trạng thái không public (DRAFT, PENDING, SUSPENDED, CLOSED, MAINTENANCE)
     * đều trả về 404 — không phân biệt "tồn tại nhưng không được xem" — để
     * ngăn enumeration oracle qua UUID.
     *
     * @param cinemaId ID của cinema
     */
    @Transactional(readOnly = true)
    public CinemaResponse getCinemaById(UUID cinemaId) {
        Cinema cinema = cinemaRepository.findById(cinemaId)
                .orElseThrow(() -> new AppException(ErrorCode.CINEMA_NOT_FOUND,
                        "Không tìm thấy cinema với id: " + cinemaId));

        if (cinema.getStatus() != CinemaStatus.ACTIVE) {
            throw new AppException(ErrorCode.CINEMA_NOT_FOUND,
                    "Không tìm thấy cinema với id: " + cinemaId);
        }

        return CinemaResponse.from(cinema);
    }

    /**
     * Lấy danh sách rạp public theo tọa độ (lat, lng).
     * Dùng 1 key Redis chứa snapshot toàn bộ rạp ACTIVE, sau đó tính khoảng cách
     * bằng Haversine theo lat/lng người dùng và sắp xếp gần -> xa.
     */
    @Transactional(readOnly = true)
    public List<CinemaResponse> getActiveCinemasByCoordinates(Double lat, Double lng) {
        if (lat == null || lng == null) {
            return List.of();
        }

        String province = mapboxService.getProvinceNameFromCoordinates(lat, lng);
        if (province == null || province.isBlank()) {
            return List.of();
        }

        List<CinemaResponse> snapshot = getCachedPublicCinemasSnapshot();
        return snapshot.stream()
                .filter(c -> province.equals(c.provinceName()))
                .map(c -> Map.entry(c,
                        haversineKm(lat, lng, c.lat().doubleValue(), c.longitude().doubleValue())))
                .sorted(Comparator.comparingDouble(Map.Entry::getValue))
                .map(Map.Entry::getKey)
                .toList();
    }

    // ─── Submit Cinema reg ─────────────────────────────────────

    /**
     * Chuyển trạng thái DRAFT → PENDING (hoặc ACTIVE nếu SUPER_ADMIN).
     * Bắt buộc cinema đang ở DRAFT.
     */
    @Transactional
    public CinemaResponse submitCinema(UUID cinemaId, User currentUser) {
        Cinema cinema = findCinemaAndVerifyOwner(cinemaId, currentUser);

        if (cinema.getStatus() != CinemaStatus.DRAFT) {
            throw new AppException(ErrorCode.CINEMA_NOT_DRAFT,
                    "Chỉ có thể submit cinema đang ở trạng thái DRAFT.");
        }

        boolean isSuperAdmin = currentUser.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN"));

        cinema.setStatus(isSuperAdmin ? CinemaStatus.ACTIVE : CinemaStatus.PENDING);
        cinema.setSubmittedAt(OffsetDateTime.now());

        return CinemaResponse.from(cinemaRepository.save(cinema));
    }

    // ─── Các hàm tiện ích ──────────────────────────────────────────────────────────────

    private Cinema findCinemaAndVerifyOwner(UUID cinemaId, User currentUser) {
        Cinema cinema = cinemaRepository.findById(cinemaId)
                .orElseThrow(() -> new AppException(ErrorCode.CINEMA_NOT_FOUND,
                        "Không tìm thấy cinema với id: " + cinemaId));

        boolean isOwner = cinema.getBrand().getOwner() != null
                && cinema.getBrand().getOwner().getUserId().equals(currentUser.getUserId());
        boolean isSuperAdmin = currentUser.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN"));

        if (!isOwner && !isSuperAdmin) {
            throw new AppException(ErrorCode.CINEMA_FORBIDDEN,
                    "Bạn không có quyền thực hiện hành động với cinema này.");
        }

        return cinema;
    }

    private CinemaDocumentType parseCinemaDocumentType(String value) {
        try {
            return CinemaDocumentType.valueOf(value);
        } catch (IllegalArgumentException e) {
            throw new AppException(ErrorCode.INVALID_DOCUMENT_TYPE,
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
        throw new AppException(ErrorCode.UNSUPPORTED_FILE_TYPE,
                "Định dạng file không được hỗ trợ. Chỉ chấp nhận ảnh (JPG, PNG, ...) và PDF.");
    }

    private List<CinemaResponse> getCachedPublicCinemasSnapshot() {
        String cachedValue = redisTemplate.opsForValue().get(PUBLIC_CINEMAS_CACHE_KEY);
        if (cachedValue != null) {
            try {
                return objectMapper.readValue(
                        cachedValue,
                        new TypeReference<>() {}
                );
            } catch (JsonProcessingException e) {
                log.warn("Lỗi khi lấy cache danh sách rạp public, key={}", PUBLIC_CINEMAS_CACHE_KEY, e);
            }
        }

        List<CinemaResponse> snapshot = cinemaRepository.findAllByStatusWithBrand(CinemaStatus.ACTIVE)
                .stream()
                .map(CinemaResponse::from)
                .toList();

        try {
            redisTemplate.opsForValue().set(
                    PUBLIC_CINEMAS_CACHE_KEY,
                    objectMapper.writeValueAsString(snapshot),
                    PUBLIC_CINEMAS_CACHE_TTL_MINUTES,
                    TimeUnit.MINUTES
            );
        } catch (JsonProcessingException e) {
            log.warn("Lỗi khi lấy cache danh sách rạp public, key={}", PUBLIC_CINEMAS_CACHE_KEY, e);
        }

        return snapshot;
    }

    private double haversineKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_KM * c;
    }

    // ─── Admin KYB Review ─────────────────────────────────────────────────────

    /**
     * Trả về trang danh sách Cinema KYB theo {@code status} (review queue cho Super Admin).
     * Nếu {@code pageable} không có sort, mặc định sắp xếp FIFO theo {@code submittedAt ASC}.
     */
    @Transactional(readOnly = true)
    public Page<CinemaKybSummaryResponse> getKybQueue(CinemaStatus status, Pageable pageable) {
        Pageable effective = pageable.getSort().isUnsorted()
                ? PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                        Sort.by("submittedAt").ascending())
                : pageable;
        return cinemaRepository.findAllByStatusWithBrand(status, effective)
                .map(CinemaKybSummaryResponse::from);
    }

    /**
     * Trả về toàn bộ thông tin hồ sơ KYB Cinema để Super Admin xem xét.
     */
    @Transactional(readOnly = true)
    public CinemaKybDetailResponse getKybDetail(UUID cinemaId) {
        Cinema cinema = cinemaRepository.findByIdWithBrandAndDocuments(cinemaId)
                .orElseThrow(() -> new AppException(ErrorCode.CINEMA_NOT_FOUND, "Không tìm thấy cinema với id: " + cinemaId));

        List<CinemaDocumentDto> documentDtos = mapKybDocuments(cinema.getDocuments());
        return CinemaKybDetailResponse.from(cinema, documentDtos);
    }

    /**
     * Duyệt hồ sơ KYB Cinema (UC-032, nhánh 4A).
     */
    @Transactional
    public CinemaKybApproveResponse approveKyb(UUID cinemaId, User currentUser) {
        Cinema cinema = cinemaRepository.findByIdWithBrandAndDocuments(cinemaId)
                .orElseThrow(() -> new AppException(ErrorCode.CINEMA_NOT_FOUND, "Không tìm thấy cinema với id: " + cinemaId));

        if (cinema.getStatus() != CinemaStatus.PENDING) {
            throw new AppException(ErrorCode.CINEMA_NOT_PENDING,
                    "Cinema phải ở trạng thái PENDING để có thể duyệt. Trạng thái hiện tại: " + cinema.getStatus());
        }

        OffsetDateTime now = OffsetDateTime.now();

        List<CinemaDocument> requiredDocs = cinema.getDocuments().stream()
                .filter(doc -> doc.getDocumentNumber() != null)
                .toList();
        requiredDocs.forEach(doc -> {
            doc.setVerificationStatus(VerificationStatus.VERIFIED);
            doc.setVerifiedBy(currentUser);
            doc.setVerifiedAt(now);
        });
        cinemaDocumentRepository.saveAll(requiredDocs);

        cinema.setStatus(CinemaStatus.ACTIVE);
        cinemaRepository.save(cinema);

        statusActionLogRepository.save(StatusActionLog.builder()
                .entityType("CINEMA")
                .entityId(cinemaId)
                .previousStatus(CinemaStatus.PENDING.name())
                .nextStatus(CinemaStatus.ACTIVE.name())
                .actionBy(currentUser)
                .build());

        String ownerEmail = cinema.getBrand() != null && cinema.getBrand().getOwner() != null
                ? cinema.getBrand().getOwner().getEmail()
                : null;
        eventPublisher.publishEvent(new CinemaKybApprovedEvent(cinemaId, cinema.getName(), ownerEmail));

        return new CinemaKybApproveResponse(cinemaId, cinema.getName(), CinemaStatus.ACTIVE,
                "Hồ sơ KYB Cinema đã được duyệt thành công.");
    }

    /**
     * Từ chối hồ sơ KYB Cinema (UC-032, nhánh 4B).
     */
    @Transactional
    public CinemaKybRejectResponse rejectKyb(UUID cinemaId, String reason, User currentUser) {
        if (reason == null || reason.isBlank()) {
            throw new AppException(ErrorCode.REJECT_REASON_REQUIRED,
                    "Lý do từ chối không được để trống.");
        }

        Cinema cinema = cinemaRepository.findByIdWithBrandAndDocuments(cinemaId)
                .orElseThrow(() -> new AppException(ErrorCode.CINEMA_NOT_FOUND, "Không tìm thấy cinema với id: " + cinemaId));

        if (cinema.getStatus() != CinemaStatus.PENDING) {
            throw new AppException(ErrorCode.CINEMA_NOT_PENDING,
                    "Cinema phải ở trạng thái PENDING để có thể từ chối. Trạng thái hiện tại: " + cinema.getStatus());
        }

        OffsetDateTime now = OffsetDateTime.now();

        List<CinemaDocument> allDocs = cinema.getDocuments();
        allDocs.forEach(doc -> {
            doc.setVerificationStatus(VerificationStatus.REJECTED);
            doc.setVerifiedBy(currentUser);
            doc.setVerifiedAt(now);
            doc.setDocumentNote(reason);
        });
        cinemaDocumentRepository.saveAll(allDocs);

        statusActionLogRepository.save(StatusActionLog.builder()
                .entityType("CINEMA")
                .entityId(cinemaId)
                .previousStatus(CinemaStatus.PENDING.name())
                .nextStatus(CinemaStatus.PENDING.name())
                .actionDescription(reason)
                .actionBy(currentUser)
                .build());

        String ownerEmail = cinema.getBrand() != null && cinema.getBrand().getOwner() != null
                ? cinema.getBrand().getOwner().getEmail()
                : null;
        eventPublisher.publishEvent(new CinemaKybRejectedEvent(cinemaId, cinema.getName(), ownerEmail, reason));

        return new CinemaKybRejectResponse(cinemaId, cinema.getName(),
                "Hồ sơ KYB Cinema đã bị từ chối. Lý do: " + reason);
    }

    private List<CinemaDocumentDto> mapKybDocuments(List<CinemaDocument> docs) {
        if (docs.isEmpty()) return List.of();

        List<UUID> docIds = docs.stream().map(CinemaDocument::getId).toList();
        Map<UUID, List<String>> mediaByDocId = verificationMediaRepository
                .findAllByCinemaDocument_IdIn(docIds)
                .stream()
                .collect(Collectors.groupingBy(
                        m -> m.getCinemaDocument().getId(),
                        Collectors.mapping(VerificationMedia::getFileUrl, Collectors.toList())));

        return docs.stream()
                .map(doc -> new CinemaDocumentDto(
                        doc.getId(),
                        doc.getDocumentType(),
                        doc.getDocumentNote(),
                        doc.getVerificationStatus(),
                        mediaByDocId.getOrDefault(doc.getId(), List.of())))
                .toList();
    }
}
