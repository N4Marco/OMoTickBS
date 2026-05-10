package com.n4marco.omotickbsserver.brand.repository;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;
import com.n4marco.omotickbsserver.user.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface BrandRepository extends JpaRepository<Brand, UUID> {

    /**
     * Tìm brand theo tên (không phân biệt hoa thường).
     */
    Optional<Brand> findByNameIgnoreCase(String name);

    /**
     * Kiểm tra tồn tại theo tên trừ một loại trạng thái (không phân biệt hoa thường).
     */
    boolean existsByNameIgnoreCaseAndStatus(String name, BrandStatus status);

    /**
     * Kiểm tra tồn tại theo tên trừ một id của brand (không phân biệt hoa thường).
     */
    boolean existsByNameIgnoreCaseAndBrandIdNot(String name, UUID brandId);

    /**
     * Kiểm tra tồn tại theo tên trừ một loại trạng thái và trừ một id của brand
     * (không phân biệt hoa thường).
     */
    boolean existsByNameIgnoreCaseAndStatusAndBrandIdNot(String name, BrandStatus status, UUID brandId);

    /**
     * Kiểm tra tồn tại theo id của brand và check có phải owner không.
     */
    boolean existsByBrandIdAndOwnerId(UUID brandId, UUID ownerId);

    /**
     * Lấy danh sách Brand theo status kèm owner.
     * countQuery riêng để tránh lỗi khi Spring Data tự sinh count từ FETCH JOIN.
     */
    @Query(value =
                "SELECT b FROM Brand b " +
                "LEFT JOIN FETCH b.owner " +
                "WHERE b.status = :status",
           countQuery =
                "SELECT COUNT(b) FROM Brand b " +
                "WHERE b.status = :status"
    )
    Page<Brand> findAllByStatusWithOwner(@Param("status") BrandStatus status, Pageable pageable);

    /**
     * Lấy Brand kèm owner, toàn bộ brand_documents và media của từng document.
     */
    @Query("SELECT b FROM Brand b " +
           "LEFT JOIN FETCH b.owner " +
           "WHERE b.brandId = :brandId"
    )
    Optional<Brand> findByIdWithOwnerAndDocuments(@Param("brandId") UUID brandId);

    /**
     * Lấy brand của user với phân trang (không lọc).
     */
    @Query(value =
                "SELECT b FROM Brand b " +
                "WHERE b.owner = :owner " +
                "ORDER BY b.createdAt DESC",
           countQuery =
                "SELECT COUNT(b) FROM Brand b " +
                "WHERE b.owner = :owner"
    )
    Page<Brand> findMyBrandsWithPagination(@Param("owner") User owner, Pageable pageable);

    /**
     * Lấy brand của user với phân trang và lọc theo status.
     */
    @Query(value =
                "SELECT b FROM Brand b " +
                "WHERE b.owner = :owner AND b.status = :status " +
                "ORDER BY b.createdAt DESC",
           countQuery =
                "SELECT COUNT(b) FROM Brand b " +
                "WHERE b.owner = :owner AND b.status = :status"
    )
    Page<Brand> findMyBrandsByStatusWithPagination(
            @Param("owner") User owner,
            @Param("status") BrandStatus status, Pageable pageable
    );
}
