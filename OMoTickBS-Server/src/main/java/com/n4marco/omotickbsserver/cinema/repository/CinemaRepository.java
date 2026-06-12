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
    Optional<Cinema> findByNameAndBrand_Id(String name, UUID brandId);

    /**
     * Tìm rạp chính (is_primary = true) của một brand.
     */
    Optional<Cinema> findByBrand_IdAndIsPrimaryTrue(UUID brandId);

    /**
     * Kiểm tra brand đã có rạp nào chưa.
     */
    boolean existsByBrand_Id(UUID brandId);

    /**
     * Lấy tất cả rạp thuộc brand.
     */
    List<Cinema> findAllByBrand_Id(UUID brandId);

    /**
     * Lấy danh sách rạp thuộc brand theo trạng thái.
     */
    List<Cinema> findAllByBrand_IdAndStatus(UUID brandId, CinemaStatus status);

    /**
     * Lấy danh sách Cinema theo status kèm brand + owner.
     * countQuery riêng để tránh lỗi khi Spring Data tự sinh count từ FETCH JOIN.
     */
    @Query(value =
            "SELECT c FROM Cinema c " +
            "LEFT JOIN FETCH c.brand b " +
            "LEFT JOIN FETCH b.owner " +
            "WHERE c.status = :status AND NOT c.isPrimary",
           countQuery =
            "SELECT COUNT(c) FROM Cinema c " +
            "WHERE c.status = :status"
    )
    Page<Cinema> findAllByStatusWithBrandExceptPrimary(@Param("status") CinemaStatus status, Pageable pageable);

    /**
     * Lấy Cinema kèm brand
     */
    @Query(value =
            "SELECT c FROM Cinema c " +
            "LEFT JOIN FETCH c.brand b " +
            "WHERE c.id = :id"
    )
    Optional<Cinema> findByIdWithBrandAndDocuments(@Param("id") UUID id);

    /**
     * Lấy toàn bộ rạp theo trạng thái kèm brand để map logo cho public API.
     */
    @Query(value =
            "SELECT c FROM Cinema c " +
            "LEFT JOIN FETCH c.brand " +
            "WHERE c.status = :status"
    )
    List<Cinema> findAllByStatusWithBrand(@Param("status") CinemaStatus status);
}
