package com.n4marco.omotickbsserver.cinema.repository;

import com.n4marco.omotickbsserver.cinema.entity.CinemaDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CinemaDocumentRepository extends JpaRepository<CinemaDocument, UUID> {

    List<CinemaDocument> findAllByCinema_CinemaId(UUID cinemaId);
}
