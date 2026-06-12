package com.n4marco.omotickbsserver.brand.service;

import com.n4marco.omotickbsserver.brand.dto.*;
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
import com.n4marco.omotickbsserver.shared.entity.LogEntityType;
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
        Page<Object[]> resultPage = brandRepository.findAllByStatusWithOwnerAndPrimaryCinema(status, effective);

        return resultPage.map(row -> {
            Brand brand = (Brand) row[0];
            Cinema cinema = (Cinema) row[1];

            return BrandReviewSummaryResponse.from(brand, cinema);
        });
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
        Brand brand = brandRepository.findByIdWithOwner(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));
        Cinema cinema = cinemaRepository.findByBrand_IdAndIsPrimaryTrue(brand.getId())
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_STATE));

        return BrandReviewDetailResponse.from(brand, cinema);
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
    public BrandKybApproveResponse approveBrand(UUID brandId, User currentUser) {
        Brand brand = brandRepository.findByIdWithOwner(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));
        if (brand.getStatus() != BrandStatus.PENDING) {
            throw new AppException(ErrorCode.INVALID_STATE);
        }

        OffsetDateTime now = OffsetDateTime.now();

        // Duyệt tất cả brand documents
        brand.getDocuments().forEach(doc -> {
            if (doc.getVerificationStatus() == VerificationStatus.PENDING) {
                doc.setVerificationStatus(VerificationStatus.VERIFIED);
                doc.setVerifiedBy(currentUser);
                doc.setVerifiedAt(now);
            }
        });

        // Activate brand
        brand.setStatus(BrandStatus.ACTIVE);
        brand.setActivatedAt(now);
        brand.setActivatedBy(currentUser);

        Cinema primaryCinema = cinemaRepository.findByBrand_IdAndIsPrimaryTrue(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_STATE));
        if (primaryCinema.getStatus() != CinemaStatus.PENDING) {
            throw new AppException(ErrorCode.INVALID_STATE);
        }

        // Verify documents
        cinemaDocumentRepository
                .findAllByCinema_IdAndDocumentNumberIsNotNull(primaryCinema.getId())
                .forEach(doc -> {
                    doc.setVerificationStatus(VerificationStatus.VERIFIED);
                    doc.setVerifiedAt(now);
                    doc.setVerifiedBy(currentUser);
                });

        // Activate primary cinema
        CinemaStatus previousCinemaStatus = primaryCinema.getStatus();
        primaryCinema.setStatus(CinemaStatus.ACTIVE);
        primaryCinema.setVerifyAt(now);
        primaryCinema.setVerifyBy(currentUser.getFullName());

        // Lưu action log cho cinema
        statusActionLogRepository.save(StatusActionLog.builder()
                .entityType(LogEntityType.CINEMA)
                .entityId(primaryCinema.getId())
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
        roleScope.setCinema(null);
        userRoleScopeRepository.save(roleScope);

        // Gán role CINEMA_MANAGER cho owner đối với rạp chính
        Role cinemaManagerRole = roleRepository.findByRoleName("CINEMA_MANAGER");
        UserRoleScope cinemaRoleScope = new UserRoleScope();
        cinemaRoleScope.setUser(brand.getOwner());
        cinemaRoleScope.setRole(cinemaManagerRole);
        cinemaRoleScope.setBrand(brand);
        cinemaRoleScope.setCinema(primaryCinema);
        userRoleScopeRepository.save(cinemaRoleScope);

        // Lưu action log cho brand
        statusActionLogRepository.save(StatusActionLog.builder()
                .entityType(LogEntityType.BRAND)
                .entityId(brandId)
                .previousStatus(BrandStatus.PENDING.name())
                .nextStatus(BrandStatus.ACTIVE.name())
                .actionBy(currentUser)
                .build()
        );

        // Publish event approve
        eventPublisher.publishEvent(new BrandApprovedEvent(brandId, brand.getOwner().getEmail()));

        return BrandKybApproveResponse.from(brand);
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
    public BrandKybRejectResponse rejectBrand(UUID brandId, String reason, User currentUser) {
        Brand brand = brandRepository.findByIdWithOwner(brandId)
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
        Brand savedBrand = brandRepository.save(brand);

        statusActionLogRepository.save(StatusActionLog.builder()
                .entityType(LogEntityType.BRAND)
                .entityId(brandId)
                .previousStatus(BrandStatus.PENDING.name())
                .nextStatus(BrandStatus.DRAFT.name())
                .actionDescription(reason)
                .actionBy(currentUser)
                .build()
        );

        // Reject Primary Cinema
        Cinema primaryCinema = cinemaRepository.findByBrand_IdAndIsPrimaryTrue(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_STATE));
        if (primaryCinema.getStatus() == CinemaStatus.PENDING) {
            primaryCinema.setStatus(CinemaStatus.DRAFT);
            primaryCinema.setRejectionMessage(reason);
            List<CinemaDocument> cinemaDocs = cinemaDocumentRepository.findAllByCinema_Id(
                    primaryCinema.getId()
            );
            cinemaDocs.forEach(doc -> {
                doc.setVerificationStatus(VerificationStatus.DRAFT);
            });
            cinemaDocumentRepository.saveAll(cinemaDocs);
            cinemaRepository.save(primaryCinema);

            statusActionLogRepository.save(StatusActionLog.builder()
                    .entityType(LogEntityType.CINEMA)
                    .entityId(primaryCinema.getId())
                    .previousStatus(CinemaStatus.PENDING.name())
                    .nextStatus(CinemaStatus.DRAFT.name())
                    .actionDescription(reason)
                    .actionBy(currentUser)
                    .build()
            );
        }

        eventPublisher.publishEvent(new BrandRejectedEvent(brandId, brand.getOwner().getEmail(), reason));

        return BrandKybRejectResponse.from(savedBrand, reason);
    }
}
