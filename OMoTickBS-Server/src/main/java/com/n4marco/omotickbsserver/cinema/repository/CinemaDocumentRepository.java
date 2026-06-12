package com.n4marco.omotickbsserver.cinema.repository;

import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocument;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocumentType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CinemaDocumentRepository extends JpaRepository<CinemaDocument, UUID> {

    /**
     * Kiểm tra tồn tại của loại tài liệu này đối với rạp.
     */
    boolean existsByCinemaAndDocumentType(Cinema cinema, CinemaDocumentType documentType);

    /**
     * Trả về tất cả documents theo cinemaId.
     */
    List<CinemaDocument> findAllByCinema_Id(UUID cinemaId);

    /**
     * Trả về danh sách giấy tờ rạp có {@code document_number IS NOT NULL}.
     * Tài liệu tùy chọn không có document_number (FOOD_SAFETY_LICENSE, CINEMA_LOCATION_LICENSE)
     * sẽ bị bỏ qua khi approve.
     */
    List<CinemaDocument> findAllByCinema_IdAndDocumentNumberIsNotNull(UUID cinemaId);

    /**
     * Trả về document theo document type.
     */
    Optional<CinemaDocument> findByCinemaAndDocumentType(Cinema cinema, CinemaDocumentType documentType);
}
