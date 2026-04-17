package com.n4marco.omotickbsserver.cinema.service;

import com.n4marco.omotickbsserver.brand.dto.CinemaDocumentDto;
import com.n4marco.omotickbsserver.cinema.dto.CinemaKybApproveResponse;
import com.n4marco.omotickbsserver.cinema.dto.CinemaKybDetailResponse;
import com.n4marco.omotickbsserver.cinema.dto.CinemaKybRejectResponse;
import com.n4marco.omotickbsserver.cinema.dto.CinemaKybSummaryResponse;
import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocument;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;
import com.n4marco.omotickbsserver.cinema.messaging.CinemaKybApprovedEvent;
import com.n4marco.omotickbsserver.cinema.messaging.CinemaKybRejectedEvent;
import com.n4marco.omotickbsserver.cinema.repository.CinemaDocumentRepository;
import com.n4marco.omotickbsserver.cinema.repository.CinemaRepository;
import com.n4marco.omotickbsserver.shared.entity.StatusActionLog;
import com.n4marco.omotickbsserver.shared.entity.VerificationMedia;
import com.n4marco.omotickbsserver.shared.entity.VerificationStatus;
import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.repository.StatusActionLogRepository;
import com.n4marco.omotickbsserver.shared.repository.VerificationMediaRepository;
import com.n4marco.omotickbsserver.user.entity.User;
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

/**
 * Xử lý nghiệp vụ duyệt hồ sơ KYB Cinema dành cho Super Admin (UC-032, BE-029).
 *
 * <p>Endpoints được phục vụ:
 * <ul>
 *   <li>GET /admin/kyb — danh sách hồ sơ KYB theo trạng thái</li>
 *   <li>GET /admin/kyb/{cinemaId} — chi tiết hồ sơ KYB</li>
 *   <li>PATCH /admin/kyb/{cinemaId}/approve — duyệt KYB (UC-032 nhánh 4A)</li>
 *   <li>PATCH /admin/kyb/{cinemaId}/reject — từ chối KYB (UC-032 nhánh 4B)</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class AdminCinemaKybService {

    private final CinemaRepository cinemaRepository;
    private final CinemaDocumentRepository cinemaDocumentRepository;
    private final VerificationMediaRepository verificationMediaRepository;
    private final StatusActionLogRepository statusActionLogRepository;
    private final ApplicationEventPublisher eventPublisher;

    // ─── Review Queue ─────────────────────────────────────────────────────────

    /**
     * Trả về trang danh sách Cinema KYB theo {@code status}.
     * Nếu {@code pageable} không có sort, mặc định sắp xếp FIFO theo {@code submittedAt ASC}.
     * Tránh N+1 bằng cách fetch JOIN brand + owner ngay trong query.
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

    // ─── Chi tiết KYB ────────────────────────────────────────────────────────

    /**
     * Trả về toàn bộ thông tin hồ sơ KYB Cinema để Super Admin xem xét:
     * thông tin rạp, brand, và danh sách giấy tờ pháp lý kèm file URLs.
     * Dùng batch query để tránh N+1 khi tải media.
     */
    @Transactional(readOnly = true)
    public CinemaKybDetailResponse getKybDetail(UUID cinemaId) {
        Cinema cinema = cinemaRepository.findByIdWithBrandAndDocuments(cinemaId)
                .orElseThrow(() -> AppException.notFound(
                        "ERR_CINEMA_NOT_FOUND", "Không tìm thấy cinema với id: " + cinemaId));

        List<CinemaDocumentDto> documentDtos = mapCinemaDocuments(cinema.getDocuments());
        return CinemaKybDetailResponse.from(cinema, documentDtos);
    }

    // ─── Duyệt KYB (UC-032 nhánh 4A) ────────────────────────────────────────

    /**
     * Duyệt hồ sơ KYB Cinema (UC-032, nhánh 4A):
     * <ol>
     *   <li>Verify cinema_documents có document_number → {@code VERIFIED}</li>
     *   <li>Chuyển Cinema.status → {@code ACTIVE}</li>
     *   <li>Ghi {@code status_action_logs}: CINEMA, PENDING→ACTIVE</li>
     *   <li>Sau DB commit, publish {@link CinemaKybApprovedEvent} → RabbitMQ</li>
     * </ol>
     *
     * @throws AppException 404 nếu cinema không tồn tại
     * @throws AppException 400 nếu cinema không ở trạng thái PENDING
     */
    @Transactional
    public CinemaKybApproveResponse approveKyb(UUID cinemaId, User currentUser) {
        Cinema cinema = cinemaRepository.findByIdWithBrandAndDocuments(cinemaId)
                .orElseThrow(() -> AppException.notFound(
                        "ERR_CINEMA_NOT_FOUND", "Không tìm thấy cinema với id: " + cinemaId));

        if (cinema.getStatus() != CinemaStatus.PENDING) {
            throw AppException.badRequest("ERR_CINEMA_NOT_PENDING",
                    "Cinema phải ở trạng thái PENDING để có thể duyệt. Trạng thái hiện tại: "
                            + cinema.getStatus());
        }

        OffsetDateTime now = OffsetDateTime.now();

        // Verify các giấy tờ có document_number (tài liệu tùy chọn không có số → bỏ qua)
        List<CinemaDocument> requiredDocs = cinemaDocumentRepository
                .findAllByCinema_CinemaIdAndDocumentNumberIsNotNull(cinemaId);
        requiredDocs.forEach(doc -> {
            doc.setVerificationStatus(VerificationStatus.VERIFIED);
            doc.setVerifiedBy(currentUser);
            doc.setVerifiedAt(now);
        });
        cinemaDocumentRepository.saveAll(requiredDocs);

        // Chuyển trạng thái cinema → ACTIVE
        cinema.setStatus(CinemaStatus.ACTIVE);
        cinemaRepository.save(cinema);

        // Ghi audit log
        statusActionLogRepository.save(StatusActionLog.builder()
                .entityType("CINEMA")
                .entityId(cinemaId)
                .previousStatus(CinemaStatus.PENDING.name())
                .nextStatus(CinemaStatus.ACTIVE.name())
                .actionBy(currentUser)
                .build());

        // Publish event sau COMMIT
        String ownerEmail = cinema.getBrand() != null && cinema.getBrand().getOwner() != null
                ? cinema.getBrand().getOwner().getEmail()
                : null;
        eventPublisher.publishEvent(new CinemaKybApprovedEvent(cinemaId, cinema.getName(), ownerEmail));

        return new CinemaKybApproveResponse(cinemaId, cinema.getName(), CinemaStatus.ACTIVE,
                "Hồ sơ KYB Cinema đã được duyệt thành công.");
    }

    // ─── Từ chối KYB (UC-032 nhánh 4B) ──────────────────────────────────────

    /**
     * Từ chối hồ sơ KYB Cinema (UC-032, nhánh 4B):
     * <ol>
     *   <li>Đánh dấu tất cả cinema_documents → {@code REJECTED} kèm lý do</li>
     *   <li>Cinema giữ nguyên {@code PENDING} — Brand Admin có thể sửa và nộp lại</li>
     *   <li>Ghi {@code status_action_logs}: CINEMA, PENDING→PENDING, kèm {@code actionReason}</li>
     *   <li>Sau DB commit, publish {@link CinemaKybRejectedEvent} → RabbitMQ</li>
     * </ol>
     *
     * @throws AppException 404 nếu cinema không tồn tại
     * @throws AppException 400 nếu cinema không ở trạng thái PENDING
     * @throws AppException 400 nếu {@code reason} null hoặc blank
     */
    @Transactional
    public CinemaKybRejectResponse rejectKyb(UUID cinemaId, String reason, User currentUser) {
        if (reason == null || reason.isBlank()) {
            throw AppException.badRequest("ERR_REJECT_REASON_REQUIRED",
                    "Lý do từ chối không được để trống.");
        }

        Cinema cinema = cinemaRepository.findByIdWithBrandAndDocuments(cinemaId)
                .orElseThrow(() -> AppException.notFound(
                        "ERR_CINEMA_NOT_FOUND", "Không tìm thấy cinema với id: " + cinemaId));

        if (cinema.getStatus() != CinemaStatus.PENDING) {
            throw AppException.badRequest("ERR_CINEMA_NOT_PENDING",
                    "Cinema phải ở trạng thái PENDING để có thể từ chối. Trạng thái hiện tại: "
                            + cinema.getStatus());
        }

        OffsetDateTime now = OffsetDateTime.now();

        // Đánh dấu tất cả cinema documents → REJECTED, lý do lưu vào documentNote
        List<CinemaDocument> allDocs = cinemaDocumentRepository.findAllByCinema_CinemaId(cinemaId);
        allDocs.forEach(doc -> {
            doc.setVerificationStatus(VerificationStatus.REJECTED);
            doc.setVerifiedBy(currentUser);
            doc.setVerifiedAt(now);
            doc.setDocumentNote(reason);
        });
        cinemaDocumentRepository.saveAll(allDocs);

        // Cinema giữ nguyên PENDING — Brand Admin bổ sung tài liệu và submit lại
        // Ghi audit log: PENDING→PENDING kèm lý do
        statusActionLogRepository.save(StatusActionLog.builder()
                .entityType("CINEMA")
                .entityId(cinemaId)
                .previousStatus(CinemaStatus.PENDING.name())
                .nextStatus(CinemaStatus.PENDING.name())
                .actionReason(reason)
                .actionBy(currentUser)
                .build());

        // Publish event sau COMMIT
        String ownerEmail = cinema.getBrand() != null && cinema.getBrand().getOwner() != null
                ? cinema.getBrand().getOwner().getEmail()
                : null;
        eventPublisher.publishEvent(new CinemaKybRejectedEvent(cinemaId, cinema.getName(), ownerEmail, reason));

        return new CinemaKybRejectResponse(cinemaId, cinema.getName(),
                "Hồ sơ KYB Cinema đã bị từ chối. Lý do: " + reason);
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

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
