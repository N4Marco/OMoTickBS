package com.n4marco.omotickbsserver.brand.service;

import com.n4marco.omotickbsserver.brand.dto.*;
import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandDocument;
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
import com.n4marco.omotickbsserver.shared.entity.StatusActionLog;
import com.n4marco.omotickbsserver.shared.entity.VerificationStatus;
import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.exception.ErrorCode;
import com.n4marco.omotickbsserver.shared.repository.StatusActionLogRepository;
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

@Service
@RequiredArgsConstructor
public class AdminBrandService {

    private final BrandRepository brandRepository;
    private final BrandDocumentRepository brandDocumentRepository;

    private final CinemaRepository cinemaRepository;
    private final CinemaDocumentRepository cinemaDocumentRepository;

    private final RoleRepository roleRepository;
    private final UserRoleScopeRepository userRoleScopeRepository;

    private final StatusActionLogRepository statusActionLogRepository;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * Lấy trang danh sách Brand theo trạng thái (status).
     *
     * @param status Trạng thái của Brand cần lọc
     * @param pageable Thông tin phân trang và sắp xếp
     * @return Trang danh sách các Brand kèm thông tin tóm tắt
     */
    @Transactional(readOnly = true)
    public Page<BrandReviewSummaryResponse> getReviewQueue(BrandStatus status, Pageable pageable) {
        Pageable effective = pageable.getSort().isUnsorted()
                ? PageRequest.of(
                        pageable.getPageNumber(),
                        pageable.getPageSize(),
                        Sort.by("createdAt").ascending())
                : pageable;
        return brandRepository.findAllByStatusWithOwner(status, effective)
                .map(BrandReviewSummaryResponse::from);
    }

    /**
     * Lấy đầy đủ thông tin hồ sơ Brand để review.
     *
     * @param brandId ID của Brand cần xem chi tiết
     * @return Đối tượng chứa chi tiết Brand và các rạp thuộc Brand
     * @throws AppException nếu không tìm thấy Brand
     */
    @Transactional(readOnly = true)
    public BrandReviewDetailResponse getBrandReviewDetail(UUID brandId) {
        Brand brand = brandRepository.findByIdWithOwnerAndDocuments(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));

        List<BrandDocumentDto> brandDocDtos = brand.getDocuments().stream()
                .map(BrandDocumentDto::from)
                .toList();

        Cinema primaryCinema = cinemaRepository.findByBrand_BrandIdAndIsPrimaryTrue(brandId);

        CinemaDto cinemaDto = CinemaDto.from(primaryCinema);

        List<CinemaDocumentDto> cinemaDocDtos = cinemaDocumentRepository.findAllByCinema_CinemaId(
                primaryCinema.getCinemaId()
        ).stream()
                .map(CinemaDocumentDto::from)
                .toList();

        return BrandReviewDetailResponse.from(brand, brandDocDtos, cinemaDto, cinemaDocDtos);
    }

    /**
     * Duyệt hồ sơ đăng ký Brand.
     *
     * @param brandId ID của Brand cần duyệt
     * @param currentUser Người dùng (Admin) thực hiện thao tác duyệt
     * @return Đối tượng phản hồi thông báo duyệt thành công
     * @throws AppException nếu không tìm thấy Brand hoặc Brand không ở trạng thái PENDING
     */
    @Transactional
    public BrandApproveResponse approveBrand(UUID brandId, User currentUser) {
        Brand brand = brandRepository.findByIdWithOwnerAndDocuments(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));
        if (brand.getStatus() != BrandStatus.PENDING) {
            throw new AppException(ErrorCode.INVALID_STATE);
        }

        OffsetDateTime now = OffsetDateTime.now();

        // Duyệt tất cả brand documents
        List<BrandDocument> brandDocs = brand.getDocuments();
        brandDocs.forEach(doc -> {
            if (doc.getVerificationStatus() == VerificationStatus.PENDING) {
                doc.setVerificationStatus(VerificationStatus.VERIFIED);
                doc.setVerifiedBy(currentUser);
                doc.setVerifiedAt(now);
            }
        });
        brandDocumentRepository.saveAll(brandDocs);

        // Activate brand
        brand.setStatus(BrandStatus.ACTIVE);
        Brand savedBrand = brandRepository.save(brand);

        Cinema primaryCinema = cinemaRepository.findByBrand_BrandIdAndIsPrimaryTrue(brandId);

        // Verify documents
        List<CinemaDocument> cinemaDocs = cinemaDocumentRepository
                .findAllByCinema_CinemaIdAndDocumentNumberIsNotNull(primaryCinema.getCinemaId());
        cinemaDocs.forEach(doc -> {
            doc.setVerificationStatus(VerificationStatus.VERIFIED);
            doc.setVerifiedBy(currentUser);
            doc.setVerifiedAt(now);
        });
        cinemaDocumentRepository.saveAll(cinemaDocs);

        // Activate primary cinema
        CinemaStatus previousCinemaStatus = primaryCinema.getStatus();
        if (previousCinemaStatus != CinemaStatus.PENDING) {
            throw new AppException(ErrorCode.INVALID_STATE);
        }
        primaryCinema.setStatus(CinemaStatus.ACTIVE);
        cinemaRepository.save(primaryCinema);

        // Lưu action log cho cinema
        statusActionLogRepository.save(StatusActionLog.builder()
                .entityType("CINEMA")
                .entityId(primaryCinema.getCinemaId())
                .previousStatus(previousCinemaStatus.name())
                .nextStatus(CinemaStatus.ACTIVE.name())
                .actionBy(currentUser)
                .build());

        // Gán role BRAND_ADMIN cho owner
        Role brandAdminRole = roleRepository.findByRoleName("BRAND_ADMIN");

        UserRoleScope roleScope = new UserRoleScope();
        roleScope.setUser(brand.getOwner());
        roleScope.setRole(brandAdminRole);
        roleScope.setBrand(brand);
        userRoleScopeRepository.save(roleScope);

        // Lưu action log cho brand
        statusActionLogRepository.save(StatusActionLog.builder()
                .entityType("BRAND")
                .entityId(brandId)
                .previousStatus(BrandStatus.PENDING.name())
                .nextStatus(BrandStatus.ACTIVE.name())
                .actionBy(currentUser)
                .build()
        );

        // Publish event approve
        eventPublisher.publishEvent(new BrandApprovedEvent(brandId, brand.getOwner().getEmail()));

        return BrandApproveResponse.from(savedBrand);
    }

    /**
     * Từ chối hồ sơ đăng ký Brand.
     *
     * @param brandId ID của Brand bị từ chối
     * @param reason Lý do từ chối
     * @param currentUser Người dùng (Admin) thực hiện thao tác từ chối
     * @return Đối tượng phản hồi thông báo từ chối thành công
     * @throws AppException nếu không tìm thấy Brand, Brand không ở trạng thái PENDING hoặc lý do bị trống
     */
    @Transactional
    public BrandRejectResponse rejectBrand(UUID brandId, String reason, User currentUser) {
        Brand brand = brandRepository.findByIdWithOwnerAndDocuments(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));

        if (brand.getStatus() != BrandStatus.PENDING) {
            throw new AppException(ErrorCode.INVALID_STATE);
        }

        // Reject Brand
        brand.setStatus(BrandStatus.DRAFT);
        brand.setRejectionMessage(reason);
        List<BrandDocument> brandDocs = brand.getDocuments();
        brandDocs.forEach(doc -> {
            doc.setVerificationStatus(VerificationStatus.DRAFT);
        });
        brandDocumentRepository.saveAll(brandDocs);
        brandRepository.save(brand);

        statusActionLogRepository.save(StatusActionLog.builder()
                .entityType("BRAND")
                .entityId(brandId)
                .previousStatus(BrandStatus.PENDING.name())
                .nextStatus(BrandStatus.DRAFT.name())
                .actionDescription(reason)
                .actionBy(currentUser)
                .build()
        );

        // Reject Primary Cinema
        Cinema primaryCinema = cinemaRepository.findByBrand_BrandIdAndIsPrimaryTrue(brandId);
        if (primaryCinema != null && primaryCinema.getStatus() == CinemaStatus.PENDING) {
            primaryCinema.setStatus(CinemaStatus.DRAFT);
            primaryCinema.setRejectionMessage(reason);
            List<CinemaDocument> cinemaDocs = cinemaDocumentRepository.findAllByCinema_CinemaId(
                    primaryCinema.getCinemaId()
            );
            cinemaDocs.forEach(doc -> {
                doc.setVerificationStatus(VerificationStatus.DRAFT);
            });
            cinemaDocumentRepository.saveAll(cinemaDocs);
            cinemaRepository.save(primaryCinema);

            statusActionLogRepository.save(StatusActionLog.builder()
                    .entityType("CINEMA")
                    .entityId(primaryCinema.getCinemaId())
                    .previousStatus(CinemaStatus.PENDING.name())
                    .nextStatus(CinemaStatus.DRAFT.name())
                    .actionDescription(reason)
                    .actionBy(currentUser)
                    .build()
            );
        }

        eventPublisher.publishEvent(new BrandRejectedEvent(brandId, brand.getOwner().getEmail(), reason));

        return new BrandRejectResponse(brandId, brand.getName(), reason);
    }
}
