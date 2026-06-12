package com.n4marco.omotickbsserver.brand.repository;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandDocument;
import com.n4marco.omotickbsserver.brand.entity.BrandDocumentType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface BrandDocumentRepository extends JpaRepository<BrandDocument, UUID> {

    /**
     * Kiểm tra tồn tại của loại tài liệu này đối với brand.
     */
    boolean existsByBrandAndDocumentType(Brand brand, BrandDocumentType documentType);

    /**
     * Trả về document theo document type.
     */
    Optional<BrandDocument> findByBrandAndDocumentType(Brand brand, BrandDocumentType documentType);
}
