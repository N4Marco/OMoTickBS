package com.n4marco.omotickbsserver.brand.service;

import com.n4marco.omotickbsserver.brand.dto.BrandApproveResponse;
import com.n4marco.omotickbsserver.brand.dto.BrandDocumentDto;
import com.n4marco.omotickbsserver.brand.dto.BrandRejectResponse;
import com.n4marco.omotickbsserver.brand.dto.BrandReviewDetailResponse;
import com.n4marco.omotickbsserver.brand.dto.BrandReviewSummaryResponse;
import com.n4marco.omotickbsserver.brand.dto.CinemaDocumentDto;
import com.n4marco.omotickbsserver.brand.dto.CinemaDto;
import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandDocument;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;
import com.n4marco.omotickbsserver.brand.messaging.BrandApprovedEvent;
import com.n4marco.omotickbsserver.brand.messaging.BrandRejectedEvent;
import com.n4marco.omotickbsserver.brand.repository.BrandDocumentRepository;
import com.n4marco.omotickbsserver.brand.repository.BrandRepository;
import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocument;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;
import com.n4marco.omotickbsserver.cinema.repository.CinemaDocumentRepository;
import com.n4marco.omotickbsserver.cinema.repository.CinemaRepository;
import com.n4marco.omotickbsserver.shared.entity.StatusActionLog;
import com.n4marco.omotickbsserver.shared.entity.VerificationMedia;
import com.n4marco.omotickbsserver.shared.entity.VerificationStatus;
import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.repository.StatusActionLogRepository;
import com.n4marco.omotickbsserver.shared.repository.VerificationMediaRepository;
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

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminBrandService {

    private final BrandRepository brandRepository;
    private final BrandDocumentRepository brandDocumentRepository;
    private final CinemaRepository cinemaRepository;
    private final CinemaDocumentRepository cinemaDocumentRepository;
    private final VerificationMediaRepository verificationMediaRepository;
    private final StatusActionLogRepository statusActionLogRepository;
    private final RoleRepository roleRepository;
    private final UserRoleScopeRepository userRoleScopeRepository;
    private final ApplicationEventPublisher eventPublisher;

    // ─── Danh sách Brand theo trạng thái (review queue) ──────────────────────────

    /**
     * Trả về trang danh sách Brand theo {@code status}.
     * Nếu {@code pageable} không có sort, mặc định sắp xếp FIFO theo {@code createdAt ASC}.
     * Tránh N+1 bằng cách fetch JOIN owner ngay trong query.
     */
    @Transactional(readOnly = true)
    public Page<BrandReviewSummaryResponse> getReviewQueue(BrandStatus status, Pageable pageable) {
        Pageable effective = pageable.getSort().isUnsorted()
                ? PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by("createdAt").ascending())
                : pageable;
        return brandRepository.findAllByStatusWithOwner(status, effective)
                .map(BrandReviewSummaryResponse::from);
    }

    // ─── Chi tiết Brand để duyệt (brand + docs + primary cinema + cinema docs) ──

    /**
     * Trả về toàn bộ thông tin cần thiết để Super Admin duyệt hồ sơ KYB:
     * brand info, brand documents (+ file URLs), rạp chính, cinema documents (+ file URLs).
     * Dùng batch queries để tránh N+1.
     */
    @Transactional(readOnly = true)
    public BrandReviewDetailResponse getBrandReviewDetail(UUID brandId) {
        Brand brand = brandRepository.findByIdWithOwnerAndDocuments(brandId)
                .orElseThrow(() -> AppException.notFound(
                        "ERR_BRAND_NOT_FOUND", "Không tìm thấy brand với id: " + brandId));

        List<BrandDocumentDto> brandDocDtos = mapBrandDocuments(brand.getDocuments());

        Cinema primaryCinema = cinemaRepository.findByBrand_BrandIdAndIsPrimaryTrue(brandId)
                .orElse(null);

        CinemaDto cinemaDto = null;
        List<CinemaDocumentDto> cinemaDocDtos = List.of();

        if (primaryCinema != null) {
            cinemaDto = CinemaDto.from(primaryCinema);
            List<CinemaDocument> cinemaDocs = cinemaDocumentRepository
                    .findAllByCinema_CinemaId(primaryCinema.getCinemaId());
            cinemaDocDtos = mapCinemaDocuments(cinemaDocs);
        }

        return new BrandReviewDetailResponse(
                brand.getBrandId(),
                brand.getName(),
                brand.getLogoUrl(),
                brand.getDescription(),
                brand.getStatus(),
                brand.getOwner() != null ? brand.getOwner().getEmail() : null,
                brand.getOwner() != null ? brand.getOwner().getFullName() : null,
                brand.getCreatedAt(),
                brand.getSubmittedAt(),
                brandDocDtos,
                cinemaDto,
                cinemaDocDtos
        );
    }

    // ─── Duyệt Brand (UC-035 nhánh Approve) ──────────────────────────────────

    /**
     * Duyệt hồ sơ đăng ký Brand theo data-flow D.2 (8A):
     * <ol>
     *   <li>Verify tất cả {@code brand_documents} → {@code VERIFIED}</li>
     *   <li>Verify {@code cinema_documents} có {@code document_number} → {@code VERIFIED}</li>
     *   <li>Chuyển {@code brands.status} → {@code ACTIVE}</li>
     *   <li>Chuyển {@code cinemas.status} (rạp chính) → {@code ACTIVE}</li>
     *   <li>INSERT {@code user_role_scopes}: owner được gán {@code BRAND_ADMIN} scope cho brand này</li>
     *   <li>Ghi {@code status_action_logs} cho BRAND và CINEMA</li>
     *   <li>Sau khi DB commit, publish {@link BrandApprovedEvent} → RabbitMQ</li>
     * </ol>
     *
     * @throws AppException 404 nếu brand không tồn tại
     * @throws AppException 400 nếu brand không ở trạng thái PENDING
     */
    @Transactional
    public BrandApproveResponse approveBrand(UUID brandId, User currentUser) {
        // 1. Tải brand + owner + documents trong 1 query (tránh N+1)
        Brand brand = brandRepository.findByIdWithOwnerAndDocuments(brandId)
                .orElseThrow(() -> AppException.notFound(
                        "ERR_BRAND_NOT_FOUND", "Không tìm thấy brand: " + brandId));

        if (brand.getStatus() != BrandStatus.PENDING) {
            throw AppException.badRequest("ERR_BRAND_NOT_PENDING",
                    "Brand phải ở trạng thái PENDING để có thể duyệt. Trạng thái hiện tại: "
                            + brand.getStatus());
        }

        // 4. Validate owner tồn tại trước khi thực hiện bất kỳ mutation nào
        if (brand.getOwner() == null) {
            throw AppException.badRequest("ERR_BRAND_NO_OWNER",
                    "Brand không có owner. Không thể approve brand không có chủ sở hữu.");
        }

        OffsetDateTime now = OffsetDateTime.now();

        // 2. Verify brand documents — reuse collection đã được FETCH JOIN khi load brand,
        //    tránh thêm 1 query không cần thiết và đảm bảo nhất quán với persistence context
        List<BrandDocument> brandDocs = brand.getDocuments();
        brandDocs.forEach(doc -> {
            doc.setVerificationStatus(VerificationStatus.VERIFIED);
            doc.setVerifiedBy(currentUser);
            doc.setVerifiedAt(now);
        });
        brandDocumentRepository.saveAll(brandDocs);

        // 3. Activate brand
        brand.setStatus(BrandStatus.ACTIVE);
        brandRepository.save(brand);

        // 4. Activate primary cinema + verify its required documents
        Cinema primaryCinema = cinemaRepository.findByBrand_BrandIdAndIsPrimaryTrue(brandId)
                .orElse(null);

        if (primaryCinema != null) {
            // Chỉ verify document có document_number (tài liệu tùy chọn bỏ qua theo spec)
            List<CinemaDocument> cinemaDocs = cinemaDocumentRepository
                    .findAllByCinema_CinemaIdAndDocumentNumberIsNotNull(primaryCinema.getCinemaId());
            cinemaDocs.forEach(doc -> {
                doc.setVerificationStatus(VerificationStatus.VERIFIED);
                doc.setVerifiedBy(currentUser);
                doc.setVerifiedAt(now);
            });
            cinemaDocumentRepository.saveAll(cinemaDocs);

            // Capture trạng thái hiện tại trước khi mutate để đảm bảo audit log chính xác
            CinemaStatus previousCinemaStatus = primaryCinema.getStatus();
            if (previousCinemaStatus != CinemaStatus.PENDING) {
                throw AppException.badRequest("ERR_CINEMA_NOT_PENDING",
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

        // 5. Gán role BRAND_ADMIN cho owner với brand scope (idempotent — không insert nếu đã tồn tại)
        Role brandAdminRole = roleRepository.findByRoleName("BRAND_ADMIN")
                .orElseThrow(() -> new IllegalStateException(
                        "Không có role nào là BRAND_ADMIN."));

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

        // 6. Ghi audit log cho brand
        statusActionLogRepository.save(StatusActionLog.builder()
                .entityType("BRAND")
                .entityId(brandId)
                .previousStatus(BrandStatus.PENDING.name())
                .nextStatus(BrandStatus.ACTIVE.name())
                .actionBy(currentUser)
                .build());

        // 7. Publish Spring Event → BrandNotificationPublisher sẽ gửi RabbitMQ sau COMMIT
        // owner != null đã được validate trước — safe to call getEmail() directly
        eventPublisher.publishEvent(new BrandApprovedEvent(brandId, brand.getOwner().getEmail()));

        return new BrandApproveResponse(brandId, brand.getName(), BrandStatus.ACTIVE,
                "Brand đã được duyệt thành công.");
    }

    // ─── Từ chối Brand (UC-035 nhánh Reject) ─────────────────────────────────────

    /**
     * Từ chối hồ sơ đăng ký Brand theo data-flow D.2 (8B):
     * <ol>
     *   <li>Đánh dấu tất cả {@code brand_documents} → {@code REJECTED} với lý do</li>
     *   <li>Brand giữ nguyên {@code PENDING} (chưa đổi status) để đối tác có thể nộp lại</li>
     *   <li>Ghi {@code status_action_logs}: BRAND, PENDING→PENDING, kèm {@code actionReason}</li>
     *   <li>Publish {@link BrandRejectedEvent} trong transaction; listener
     *       {@code @TransactionalEventListener(AFTER_COMMIT)} mới gửi RabbitMQ sau khi DB commit</li>
     * </ol>
     *
     * @throws AppException 404 nếu brand không tồn tại
     * @throws AppException 400 nếu brand không ở trạng thái PENDING
     * @throws AppException 400 nếu brand không có owner
     * @throws AppException 400 nếu {@code reason} null hoặc blank
     */
    @Transactional
    public BrandRejectResponse rejectBrand(UUID brandId, String reason, User currentUser) {
        if (reason == null || reason.isBlank()) {
            throw AppException.badRequest("ERR_REJECT_REASON_REQUIRED",
                    "Lý do từ chối không được để trống.");
        }

        Brand brand = brandRepository.findByIdWithOwnerAndDocuments(brandId)
                .orElseThrow(() -> AppException.notFound(
                        "ERR_BRAND_NOT_FOUND", "Không tìm thấy brand: " + brandId));

        if (brand.getStatus() != BrandStatus.PENDING) {
            throw AppException.badRequest("ERR_BRAND_NOT_PENDING",
                    "Brand phải ở trạng thái PENDING để có thể từ chối. Trạng thái hiện tại: "
                            + brand.getStatus());
        }

        if (brand.getOwner() == null) {
            throw AppException.badRequest("ERR_BRAND_NO_OWNER",
                    "Brand không có owner. Không thể từ chối brand không có chủ sở hữu.");
        }

        OffsetDateTime now = OffsetDateTime.now();

        // Đánh dấu tất cả brand documents → REJECTED, lý do lưu vào documentNote
        List<BrandDocument> brandDocs = brand.getDocuments();
        brandDocs.forEach(doc -> {
            doc.setVerificationStatus(VerificationStatus.REJECTED);
            doc.setVerifiedBy(currentUser);
            doc.setVerifiedAt(now);
            doc.setDocumentNote(reason);
        });
        brandDocumentRepository.saveAll(brandDocs);

        // Brand giữ nguyên PENDING — đối tác bổ sung tài liệu và submit lại
        // Ghi audit log: PENDING→PENDING kèm lý do (không phải status transition)
        statusActionLogRepository.save(StatusActionLog.builder()
                .entityType("BRAND")
                .entityId(brandId)
                .previousStatus(BrandStatus.PENDING.name())
                .nextStatus(BrandStatus.PENDING.name())
                .actionReason(reason)
                .actionBy(currentUser)
                .build());

        // owner != null đã được validate trước — safe to call getEmail() directly
        eventPublisher.publishEvent(new BrandRejectedEvent(brandId, brand.getOwner().getEmail(), reason));

        return new BrandRejectResponse(brandId, brand.getName(),
                "Brand đã bị từ chối. Lý do: " + reason);
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────────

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
                .map(doc -> new BrandDocumentDto(
                        doc.getId(),
                        doc.getDocumentType(),
                        doc.getDocumentNote(),
                        doc.getVerificationStatus(),
                        mediaByDocId.getOrDefault(doc.getId(), List.of())))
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
                .map(doc -> new CinemaDocumentDto(
                        doc.getId(),
                        doc.getDocumentType(),
                        doc.getDocumentNote(),
                        doc.getVerificationStatus(),
                        mediaByDocId.getOrDefault(doc.getId(), List.of())))
                .toList();
    }
}
