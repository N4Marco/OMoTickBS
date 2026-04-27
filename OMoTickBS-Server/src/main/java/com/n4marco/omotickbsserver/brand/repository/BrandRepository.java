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

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndStatus(String name, BrandStatus status);

    boolean existsByNameIgnoreCaseAndBrandIdNot(String name, UUID brandId);

    boolean existsByNameIgnoreCaseAndStatusAndBrandIdNot(String name, BrandStatus status, UUID brandId);

    boolean existsByNameIgnoreCaseAndOwner_UserIdNot(String name, UUID userId);

    /**
     * Tải danh sách Brand theo status kèm owner (tránh N+1 khi map sang DTO).
     * countQuery riêng để tránh lỗi khi Spring Data tự sinh count từ FETCH JOIN.
     */
    @Query(value = "SELECT b FROM Brand b LEFT JOIN FETCH b.owner WHERE b.status = :status",
           countQuery = "SELECT COUNT(b) FROM Brand b WHERE b.status = :status")
    Page<Brand> findAllByStatusWithOwner(@Param("status") BrandStatus status, Pageable pageable);

    /**
     * Tải Brand kèm owner, toàn bộ brand_documents và media của từng document.
     */
    @Query("SELECT DISTINCT b FROM Brand b " +
           "LEFT JOIN FETCH b.owner " +
           "WHERE b.brandId = :brandId")
    Optional<Brand> findByIdWithOwnerAndDocuments(@Param("brandId") UUID brandId);

    /**
     * Tìm brand của user với phân trang (không lọc).
     */
    @Query(value = "SELECT DISTINCT b FROM Brand b WHERE b.owner = :owner ORDER BY b.createdAt DESC",
           countQuery = "SELECT COUNT(b) FROM Brand b WHERE b.owner = :owner")
    Page<Brand> findMyBrandsWithPagination(@Param("owner") User owner, Pageable pageable);

    /**
     * Tìm brand của user với phân trang và bộ lọc status.
     */
    @Query(value = "SELECT DISTINCT b FROM Brand b WHERE b.owner = :owner AND b.status = :status ORDER BY b.createdAt DESC",
           countQuery = "SELECT COUNT(b) FROM Brand b WHERE b.owner = :owner AND b.status = :status")
    Page<Brand> findMyBrandsByStatusWithPagination(@Param("owner") User owner, @Param("status") BrandStatus status, Pageable pageable);
}
