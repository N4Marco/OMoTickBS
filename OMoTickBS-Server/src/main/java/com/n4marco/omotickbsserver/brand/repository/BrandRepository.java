package com.n4marco.omotickbsserver.brand.repository;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;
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

    boolean existsByNameIgnoreCaseAndBrandIdNot(String name, UUID brandId);

    /**
     * Tải danh sách Brand theo status kèm owner (tránh N+1 khi map sang DTO).
     * countQuery riêng để tránh lỗi khi Spring Data tự sinh count từ FETCH JOIN.
     */
    @Query(value = "SELECT b FROM Brand b LEFT JOIN FETCH b.owner WHERE b.status = :status",
           countQuery = "SELECT COUNT(b) FROM Brand b WHERE b.status = :status")
    Page<Brand> findAllByStatusWithOwner(@Param("status") BrandStatus status, Pageable pageable);

    /**
     * Tải Brand kèm owner và toàn bộ brand_documents (dùng cho màn hình review chi tiết).
     * DISTINCT để tránh trùng dòng khi JOIN FETCH collection.
     */
    @Query("SELECT DISTINCT b FROM Brand b LEFT JOIN FETCH b.owner LEFT JOIN FETCH b.documents WHERE b.brandId = :brandId")
    Optional<Brand> findByIdWithOwnerAndDocuments(@Param("brandId") UUID brandId);
}
