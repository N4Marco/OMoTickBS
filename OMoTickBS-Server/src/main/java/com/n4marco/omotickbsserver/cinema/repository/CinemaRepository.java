package com.n4marco.omotickbsserver.cinema.repository;

import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CinemaRepository extends JpaRepository<Cinema, UUID> {

    /**
     * Tìm rạp chính (is_primary = true) của một brand.
     * DB đảm bảo tính duy nhất qua partial unique index (idx_cinemas_one_primary_per_brand),
     * nên kết quả trả về tối đa 1 bản ghi.
     */
    Optional<Cinema> findByBrand_BrandIdAndIsPrimaryTrue(UUID brandId);
}
