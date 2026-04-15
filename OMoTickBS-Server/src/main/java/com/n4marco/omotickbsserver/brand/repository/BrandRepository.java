package com.n4marco.omotickbsserver.brand.repository;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface BrandRepository extends JpaRepository<Brand, UUID> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndBrandIdNot(String name, UUID brandId);
}
