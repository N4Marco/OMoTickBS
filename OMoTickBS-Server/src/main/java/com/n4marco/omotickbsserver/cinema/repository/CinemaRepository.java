package com.n4marco.omotickbsserver.cinema.repository;

import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CinemaRepository extends JpaRepository<Cinema, UUID> {

    /** Tìm rạp chính (is_primary = true) của một brand. */
    Optional<Cinema> findFirstByBrand_BrandIdAndIsPrimaryTrue(UUID brandId);
}
