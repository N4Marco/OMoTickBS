package com.n4marco.omotickbsserver.cinema.service;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.cinema.dto.*;
import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;
import com.n4marco.omotickbsserver.cinema.messaging.CinemaKybApprovedEvent;
import com.n4marco.omotickbsserver.cinema.messaging.CinemaKybRejectedEvent;
import com.n4marco.omotickbsserver.cinema.repository.CinemaRepository;
import com.n4marco.omotickbsserver.shared.entity.LogEntityType;
import com.n4marco.omotickbsserver.shared.entity.StatusActionLog;
import com.n4marco.omotickbsserver.shared.entity.VerificationStatus;
import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.exception.ErrorCode;
import com.n4marco.omotickbsserver.shared.repository.StatusActionLogRepository;
import com.n4marco.omotickbsserver.user.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminCinemaService {

    private final CinemaRepository cinemaRepository;
    private final StatusActionLogRepository statusActionLogRepository;

    private final ApplicationEventPublisher eventPublisher;

    /**
     * Lấy trang danh sách hồ sơ Cinema KYB theo trạng thái (status).
     *
     * @param status Trạng thái của Cinema KYB cần lọc
     * @param pageable Thông tin phân trang và sắp xếp
     * @return Trang danh sách các Cinema KYB kèm thông tin tóm tắt
     */
    @Transactional(readOnly = true)
    public Page<CinemaReviewSummaryResponse> getKybQueue(CinemaStatus status, Pageable pageable) {
        Pageable effective = pageable.getSort().isUnsorted()
                ? PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                Sort.by("submittedAt").ascending())
                : pageable;

        return cinemaRepository.findAllByStatusWithBrandExceptPrimary(status, effective)
                .map(CinemaReviewSummaryResponse::from);
    }

    /**
     * Lấy toàn bộ thông tin hồ sơ KYB Cinema để review.
     *
     * @param cinemaId ID của Cinema cần xem chi tiết
     * @return Đối tượng chứa chi tiết Cinema KYB
     * @throws AppException nếu không tìm thấy Cinema
     */
    @Transactional(readOnly = true)
    public CinemaReviewDetailResponse getKybDetail(UUID cinemaId) {
        Cinema cinema = cinemaRepository.findById(cinemaId)
                .orElse(null);
        if (cinema == null) {
            return null;
        }
        return CinemaReviewDetailResponse.from(cinema);
    }

    /**
     * Duyệt hồ sơ KYB Cinema.
     *
     * @param cinemaId ID của Cinema cần duyệt
     * @param currentUser Người dùng (Admin) thực hiện thao tác duyệt
     * @return Đối tượng phản hồi thông báo duyệt thành công
     * @throws AppException nếu không tìm thấy Cinema hoặc Cinema không ở trạng thái PENDING
     */
    @Transactional
    public CinemaKybApproveResponse approveKyb(UUID cinemaId, User currentUser) {
        Cinema cinema = cinemaRepository.findByIdWithBrandAndDocuments(cinemaId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));

        if (cinema.getStatus() != CinemaStatus.PENDING) {
            throw new AppException(ErrorCode.INVALID_STATE);
        }

        // Duyệt tất cả documents
        OffsetDateTime now = OffsetDateTime.now();
        cinema.getDocuments().stream()
                .filter(doc -> doc.getDocumentNumber() != null)
                .forEach(doc -> {
                    doc.setVerificationStatus(VerificationStatus.VERIFIED);
                    doc.setVerifiedBy(currentUser);
                    doc.setVerifiedAt(now);
                });

        // Chuyển status của cinema sang active, ghi thông tin verify
        cinema.setStatus(CinemaStatus.ACTIVE);
        cinema.setVerifyAt(now);
        cinema.setVerifyBy(currentUser.getFullName());

        // Ghi log và bắn event
        saveStatusActionLog(cinemaId, CinemaStatus.PENDING, CinemaStatus.ACTIVE, null, currentUser);
        eventPublisher.publishEvent(
                new CinemaKybApprovedEvent(cinemaId, cinema.getName(), extractOwnerEmail(cinema))
        );

        return CinemaKybApproveResponse.from(cinemaRepository.save(cinema));
    }

    /**
     * Từ chối hồ sơ KYB Cinema.
     *
     * @param cinemaId ID của Cinema bị từ chối
     * @param reason Lý do từ chối
     * @param currentUser Người dùng (Admin) thực hiện thao tác từ chối
     * @return Đối tượng phản hồi thông báo từ chối thành công
     * @throws AppException nếu không tìm thấy Cinema, Cinema không ở trạng thái PENDING hoặc lý do bị trống
     */
    @Transactional
    public CinemaKybRejectResponse rejectKyb(UUID cinemaId, String reason, User currentUser) {
        if (reason == null || reason.isBlank()) {
            throw new AppException(ErrorCode.VALIDATION);
        }

        Cinema cinema = cinemaRepository.findByIdWithBrandAndDocuments(cinemaId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));
        if (cinema.getStatus() != CinemaStatus.PENDING ) {
            throw new AppException(ErrorCode.INVALID_STATE);
        }

        // Chuyển toàn bộ tài liệu về DRAFT kèm lý do từ chối
        cinema.getDocuments().forEach(doc -> {
            doc.setVerificationStatus(VerificationStatus.DRAFT);
            doc.setDocumentNote(reason);
        });

        // Chuyển state của cinema về draft
        cinema.setStatus(CinemaStatus.DRAFT);
        cinema.setRejectionMessage(reason);

        // Ghi log và bắn event
        saveStatusActionLog(cinemaId, CinemaStatus.PENDING, CinemaStatus.DRAFT, reason, currentUser);
        eventPublisher.publishEvent(
                new CinemaKybRejectedEvent(cinemaId, cinema.getName(), extractOwnerEmail(cinema), reason)
        );

        return CinemaKybRejectResponse.from(cinemaRepository.save(cinema));
    }

    // Private helper methods --------------------------------------------------

    private String extractOwnerEmail(Cinema cinema) {
        return Optional.ofNullable(cinema.getBrand())
                .map(Brand::getOwner)
                .map(User::getEmail)
                .orElse(null);
    }

    private void saveStatusActionLog(
            UUID entityId,
            CinemaStatus previous,
            CinemaStatus next,
            String description,
            User actor
    ) {
        statusActionLogRepository.save(StatusActionLog.builder()
                .entityType(LogEntityType.CINEMA)
                .entityId(entityId)
                .previousStatus(previous.name())
                .nextStatus(next.name())
                .actionDescription(description)
                .actionBy(actor)
                .build());
    }
}
