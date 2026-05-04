package com.n4marco.omotickbsserver.brand.repository;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandDocument;
import com.n4marco.omotickbsserver.brand.entity.BrandDocumentType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BrandDocumentRepository extends JpaRepository<BrandDocument, UUID> {

    Optional<BrandDocument> findByBrandAndDocumentType(Brand brand, BrandDocumentType documentType);

    /** Lấy tất cả giấy tờ của một Brand (dùng khi approve). */
    List<BrandDocument> findAllByBrand_BrandId(UUID brandId);
}
