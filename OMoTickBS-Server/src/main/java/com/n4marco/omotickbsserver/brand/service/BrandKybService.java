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
import com.n4marco.omotickbsserver.shared.exception.ErrorCode;
import com.n4marco.omotickbsserver.shared.repository.VerificationMediaRepository;
import com.n4marco.omotickbsserver.shared.util.MediaUtil;
import com.n4marco.omotickbsserver.shared.service.StorageService;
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
public class BrandKybService {

    private static final String BRAND_DOCS_FOLDER  = "brands/documents";
    private static final String BRAND_LOGOS_FOLDER = "brands/logos";

    private final BrandRepository brandRepository;
    private final BrandDocumentRepository brandDocumentRepository;
    private final VerificationMediaRepository verificationMediaRepository;

    private final StorageService storageService;

    /**
     * Kiểm tra tên brand bị trùng trong danh sách các brand đang active.
     *
     * @param name Tên brand so sánh
     * @param brandId Id brand so sánh, brandId null có nghĩa là chưa tạo draft, nếu có thì đang là draft.
     * @return true nếu trùng, false nếu không trùng
     */
    public CheckNameResponse checkName(String name, UUID brandId) {
        boolean exists;
        if (brandId != null) {
            Brand brand = brandRepository.findById(brandId).orElse(null);
            if (brand != null && brand.getStatus() != BrandStatus.ACTIVE) {
                exists = brandRepository.existsByNameIgnoreCaseAndStatusAndBrandIdNot(
                        name, BrandStatus.ACTIVE, brandId
                );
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
     *
     * @param request Thông tin cơ bản để tạo Brand (tên, mô tả)
     * @param currentUser Người dùng đang thực hiện yêu cầu
     * @param logoFile File logo tải lên (nếu có)
     * @return Đối tượng chứa thông tin Brand vừa tạo
     * @throws AppException nếu tên Brand đã tồn tại và đang hoạt động
     */
    @Transactional
    public BrandResponse createInfoDraft(CreateBrandRequest request, User currentUser, MultipartFile logoFile) {
        if (brandRepository.existsByNameIgnoreCaseAndStatus(request.name(), BrandStatus.ACTIVE)) {
            throw new AppException(ErrorCode.ALREADY_EXISTS);
        }

        String logoUrl = null;
        if (logoFile != null && !logoFile.isEmpty()) {
            logoUrl = storageService.uploadFile(logoFile, BRAND_LOGOS_FOLDER);
        }

        Brand brand = Brand.builder()
                .name(request.name())
                .description(request.description())
                .owner(currentUser)
                .status(BrandStatus.DRAFT)
                .logoUrl(logoUrl)
                .build();

        return BrandResponse.from(brandRepository.save(brand));
    }

    /**
     * Cập nhật thông tin cơ bản cho Brand đang ở trạng thái DRAFT.
     *
     * @param brandId ID của Brand cần cập nhật
     * @param request Thông tin cập nhật (tên, mô tả, yêu cầu xóa logo)
     * @param logoFile File logo tải lên thay thế (nếu có)
     * @return Đối tượng chứa thông tin Brand sau khi cập nhật
     * @throws AppException nếu Brand không tồn tại, không ở trạng thái DRAFT hoặc tên Brand mới đã bị trùng
     */
    @Transactional
    public BrandResponse updateInfoDraft(UUID brandId, UpdateBrandRequest request, MultipartFile logoFile) {
        Brand brand = brandRepository.findById(brandId)
                .orElseThrow(() ->
                        new AppException(ErrorCode.NOT_FOUND, Map.of("resource", "Brand", "id", brandId))
                );

        if (brand.getStatus() != BrandStatus.DRAFT) {
            throw new AppException(
                    ErrorCode.INVALID_STATE,
                    Map.of("expected", "DRAFT", "current", brand.getStatus())
            );
        }

        updateBrandBasicInfo(brand, request, logoFile);
        return BrandResponse.from(brandRepository.save(brand));
    }

    /**
     * Cập nhật thông tin cơ bản cho Brand đang ở trạng thái ACTIVE.
     *
     * @param brandId ID của Brand cần cập nhật
     * @param request Thông tin cập nhật (tên, mô tả, yêu cầu xóa logo)
     * @param logoFile File logo tải lên thay thế (nếu có)
     * @return Đối tượng chứa thông tin Brand sau khi cập nhật
     * @throws AppException nếu Brand không tồn tại, không ở trạng thái ACTIVE hoặc tên Brand mới đã bị trùng
     */
    @Transactional
    public BrandResponse updateBrand(UUID brandId, UpdateBrandRequest request, MultipartFile logoFile) {
        Brand brand = brandRepository.findById(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));

        if (brand.getStatus() != BrandStatus.ACTIVE) {
            throw new AppException(
                    ErrorCode.INVALID_STATE,
                    Map.of("expected", "ACTIVE", "current", brand.getStatus())
            );
        }

        updateBrandBasicInfo(brand, request, logoFile);
        return BrandResponse.from(brandRepository.save(brand));
    }

    private void updateBrandBasicInfo(Brand brand, UpdateBrandRequest request, MultipartFile logoFile) {
        if (request.name() != null) {
            if (request.name().isBlank()) {
                throw new AppException(ErrorCode.VALIDATION);
            }
            if (brand.getStatus() != BrandStatus.ACTIVE) {
                if (brandRepository.existsByNameIgnoreCaseAndStatusAndBrandIdNot(
                        request.name(), BrandStatus.ACTIVE, brand.getBrandId())
                ) {
                    throw new AppException(
                            ErrorCode.ALREADY_EXISTS,
                            Map.of("resource", "Brand", "field", "name")
                    );
                }
            } else {
                if (brandRepository.existsByNameIgnoreCaseAndBrandIdNot(request.name(), brand.getBrandId())) {
                    throw new AppException(
                            ErrorCode.ALREADY_EXISTS,
                            Map.of("resource", "Brand", "field", "name")
                    );
                }
            }
            brand.setName(request.name());
        }

        if (logoFile != null && !logoFile.isEmpty()) {
            String logoUrl = storageService.uploadFile(logoFile, BRAND_LOGOS_FOLDER);
            brand.setLogoUrl(logoUrl);
        } else if (Boolean.TRUE.equals(request.removeLogo())) {
            brand.setLogoUrl(null);
        }

        if (request.description() != null) {
            brand.setDescription(request.description());
        }
    }

    /**
     * Tải lên tài liệu pháp lý cho một loại tài liệu cụ thể của Brand.
     *
     * @param brandId ID của Brand
     * @param documentType Loại tài liệu (VD: BUSINESS_REGISTRATION_CERTIFICATE)
     * @param files Danh sách file tải lên
     * @param note Ghi chú về tài liệu
     * @return Danh sách ID của các tài liệu đã tải lên
     * @throws AppException nếu ID không hợp lệ hoặc tải file thất bại
     */
    @Transactional
    public DocumentUploadResponse uploadDocumentsDraft(
            UUID brandId,
            String documentType,
            List<MultipartFile> files,
            String note) {
        return handleDocumentUpdate(brandId, documentType, files, List.of(), List.of(), note);
    }

    /**
     * Cập nhật tài liệu pháp lý cho Brand (hỗ trợ giữ lại, xóa bớt hoặc thêm mới file).
     *
     * @param brandId ID của Brand
     * @param documentType Loại tài liệu
     * @param files Danh sách file tải lên mới
     * @param retainedIds Danh sách ID các file muốn giữ lại
     * @param deletedIds Danh sách ID các file muốn xóa
     * @param note Ghi chú về tài liệu
     * @return Danh sách ID của các tài liệu sau khi cập nhật
     * @throws AppException nếu số lượng file vượt quá giới hạn
     */
    @Transactional
    public DocumentUploadResponse updateDocumentDraft(
            UUID brandId,
            String documentType,
            List<MultipartFile> files,
            List<UUID> retainedIds,
            List<UUID> deletedIds,
            String note) {
        return handleDocumentUpdate(brandId, documentType, files, retainedIds, deletedIds, note);
    }

    private DocumentUploadResponse handleDocumentUpdate(
            UUID brandId,
            String documentType,
            List<MultipartFile> files,
            List<UUID> retainedIds,
            List<UUID> deletedIds,
            String note
    ) {
        Brand brand = brandRepository.findById(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));
        BrandDocumentType docType = BrandDocumentType.valueOf(documentType);
        Optional<BrandDocument> currentDoc = brandDocumentRepository.findByBrandAndDocumentType(brand, docType);

        // Normalize
        List<MultipartFile> newFiles = files == null ? List.of() : files.stream()
                .filter(file -> file != null && !file.isEmpty())
                .toList();
        List<UUID> safeRetainedIds = retainedIds == null ? List.of() : retainedIds;
        List<UUID> safeDeletedIds = deletedIds == null ? List.of() : deletedIds;

        // Kiểm tra vượt số lượng file
        int maxFiles = switch (docType) {
            case BUSINESS_REGISTRATION_CERTIFICATE -> 2;
            case FILM_SCREENING_LICENSE, TRADEMARK_CERTIFICATE -> 1;
        };

        int finalFileCount = safeRetainedIds.size() + newFiles.size();
        if (finalFileCount > maxFiles) {
            throw new AppException(ErrorCode.FILE_LIMIT, Map.of("max", maxFiles));
        }

        // Nếu không có file nào thì xóa document, xóa files
        if (finalFileCount == 0) {
            currentDoc.ifPresent(oldDoc -> {
                for (VerificationMedia m : oldDoc.getMediaList()) {
                    storageService.deleteFile(m.getFileUrl());
                }
                brand.getDocuments().remove(oldDoc);
                brandDocumentRepository.delete(oldDoc);
                brandDocumentRepository.flush();
            });
            return new DocumentUploadResponse(List.of());
        }

        // Lưu doc
        BrandDocument doc = currentDoc.orElseGet(() -> BrandDocument.builder()
                .brand(brand)
                .documentType(docType)
                .build()
        );

        if (note != null) {
            doc.setDocumentNote(note.isBlank() ? null : note);
        }

        if (doc.getId() == null) {
            doc = brandDocumentRepository.save(doc);
            brand.getDocuments().add(doc);
        }

        // Nếu trong danh sách xóa có thì xóa
        if (!safeDeletedIds.isEmpty()) {
            List<VerificationMedia> toDelete = doc.getMediaList().stream()
                    .filter(m -> safeDeletedIds.contains(m.getId()))
                    .toList();
            for (VerificationMedia m : toDelete) {
                storageService.deleteFile(m.getFileUrl());
                doc.getMediaList().remove(m);
            }
        }

        // Xóa những id bị chồng chéo không trong retained
        doc.getMediaList().removeIf(media -> !safeRetainedIds.contains(media.getId()));

        // Upload files trong Multipart
        for (MultipartFile file : newFiles) {
            MediaType fileType = MediaUtil.resolveMediaType(file.getOriginalFilename(), file.getContentType());
            String fileUrl = storageService.uploadFile(file, BRAND_DOCS_FOLDER);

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
     * Gửi hồ sơ đăng ký Brand để chờ phê duyệt.
     *
     * @param brandId ID của Brand cần gửi
     * @return Đối tượng chứa thông tin Brand sau khi gửi thành công
     * @throws AppException nếu Brand không tồn tại hoặc không ở trạng thái DRAFT
     */
    @Transactional
    public BrandResponse submit(UUID brandId) {
        Brand brand = brandRepository.findById(brandId)
                .orElseThrow(() ->
                        new AppException(ErrorCode.NOT_FOUND, Map.of("resource", "Brand", "id", brandId))
                );

        if (brand.getStatus() != BrandStatus.DRAFT) {
            throw new AppException(
                    ErrorCode.INVALID_STATE,
                    Map.of("expected", "DRAFT", "current", brand.getStatus())
            );
        }

        brand.setStatus(BrandStatus.PENDING);
        brand.setSubmittedAt(OffsetDateTime.now());

        return BrandResponse.from(brandRepository.save(brand));
    }

    /**
     * Lấy danh sách hồ sơ Brand thuộc về người dùng hiện tại (có phân trang và lọc theo trạng thái).
     *
     * @param currentUser Người dùng đang thực hiện yêu cầu
     * @param status Trạng thái cần lọc (có thể null)
     * @param page Chỉ số trang
     * @param size Kích thước trang
     * @return Trang danh sách các Brand tóm tắt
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

    /**
     * Lấy chi tiết hồ sơ Brand theo ID.
     *
     * @param brandId ID của Brand cần lấy chi tiết
     * @return Đối tượng chứa thông tin chi tiết của Brand
     * @throws AppException nếu không tìm thấy Brand
     */
    @Transactional(readOnly = true)
    public BrandResponse getBrandById(UUID brandId) {
        Brand brand = brandRepository.findByIdWithOwnerAndDocuments(brandId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));

        return BrandResponse.from(brand);
    }
}
