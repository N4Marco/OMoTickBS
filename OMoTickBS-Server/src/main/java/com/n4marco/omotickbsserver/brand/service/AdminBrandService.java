package com.n4marco.omotickbsserver.brand.service;

import com.n4marco.omotickbsserver.brand.dto.BrandDocumentDto;
import com.n4marco.omotickbsserver.brand.dto.BrandReviewDetailResponse;
import com.n4marco.omotickbsserver.brand.dto.BrandReviewSummaryResponse;
import com.n4marco.omotickbsserver.brand.dto.CinemaDocumentDto;
import com.n4marco.omotickbsserver.brand.dto.CinemaDto;
import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandDocument;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;
import com.n4marco.omotickbsserver.brand.repository.BrandRepository;
import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocument;
import com.n4marco.omotickbsserver.cinema.repository.CinemaDocumentRepository;
import com.n4marco.omotickbsserver.cinema.repository.CinemaRepository;
import com.n4marco.omotickbsserver.shared.entity.VerificationMedia;
import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.repository.VerificationMediaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminBrandService {

    private final BrandRepository brandRepository;
    private final CinemaRepository cinemaRepository;
    private final CinemaDocumentRepository cinemaDocumentRepository;
    private final VerificationMediaRepository verificationMediaRepository;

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
