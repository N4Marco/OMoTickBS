package com.n4marco.omotickbsserver.cinema.repository;

import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CinemaRepository extends JpaRepository<Cinema, UUID> {

    /**
     * Tìm rạp theo tên và brand.
     */
    Optional<Cinema> findByNameAndBrand_BrandId(String name, UUID brandId);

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

    /**
     * Tải danh sách Cinema theo status kèm brand + owner (tránh N+1 khi map sang DTO).
     * countQuery riêng để tránh lỗi khi Spring Data tự sinh count từ FETCH JOIN.
     * Dùng cho review queue KYB của Super Admin.
     */
    @Query(value = "SELECT c FROM Cinema c LEFT JOIN FETCH c.brand b LEFT JOIN FETCH b.owner WHERE c.status = :status",
           countQuery = "SELECT COUNT(c) FROM Cinema c WHERE c.status = :status")
    Page<Cinema> findAllByStatusWithBrand(@Param("status") CinemaStatus status, Pageable pageable);

    /**
     * Tải Cinema kèm brand, owner và toàn bộ cinema_documents (dùng cho màn hình review KYB chi tiết).
     * DISTINCT để tránh trùng dòng khi JOIN FETCH collection.
     * Dùng bởi AdminCinemaKybService.
     */
    @Query("SELECT DISTINCT c FROM Cinema c LEFT JOIN FETCH c.brand b LEFT JOIN FETCH b.owner LEFT JOIN FETCH c.documents WHERE c.cinemaId = :cinemaId")
    Optional<Cinema> findByIdWithBrandAndDocuments(@Param("cinemaId") UUID cinemaId);

    /**
     * Tìm rạp theo tỉnh thành và trạng thái. Dùng cho Public API lấy rạp theo khu vực.
     * Trả kèm brand để lấy logo.
     */
    @Query("SELECT c FROM Cinema c LEFT JOIN FETCH c.brand WHERE c.provinceName = :provinceName AND c.status = :status")
    List<Cinema> findAllByProvinceNameAndStatusWithBrand(@Param("provinceName") String provinceName, @Param("status") CinemaStatus status);

    /**
     * Lấy toàn bộ rạp theo trạng thái kèm brand để map logo cho public API.
     */
    @Query("SELECT c FROM Cinema c LEFT JOIN FETCH c.brand WHERE c.status = :status")
    List<Cinema> findAllByStatusWithBrand(@Param("status") CinemaStatus status);
}
