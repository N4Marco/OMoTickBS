package com.n4marco.omotickbsserver.cinema.repository;

import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CinemaRepository extends JpaRepository<Cinema, UUID> {

    /**
     * Tìm rạp chính (is_primary = true) của một brand.
     * DB đảm bảo tính duy nhất qua partial unique index (idx_cinemas_one_primary_per_brand),
     * nên kết quả trả về tối đa 1 bản ghi.
     */
    Optional<Cinema> findByBrand_BrandIdAndIsPrimaryTrue(UUID brandId);

    /**
     * Kiểm tra brand đã có rạp nào chưa — dùng để xác định is_primary khi tạo rạp mới.
     */
    boolean existsByBrand_BrandId(UUID brandId);

    /**
     * Lấy tất cả rạp thuộc brand.
     */
    List<Cinema> findAllByBrand_BrandId(UUID brandId);

    /**
     * Lấy rạp thuộc brand theo trạng thái.
     */
    List<Cinema> findAllByBrand_BrandIdAndStatus(UUID brandId, CinemaStatus status);
}
