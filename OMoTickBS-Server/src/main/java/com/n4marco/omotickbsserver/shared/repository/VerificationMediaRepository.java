package com.n4marco.omotickbsserver.shared.repository;

import com.n4marco.omotickbsserver.shared.entity.VerificationMedia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface VerificationMediaRepository extends JpaRepository<VerificationMedia, UUID> {

    /** Tải tất cả media của nhiều brand_documents trong một query (batch). */
    List<VerificationMedia> findAllByBrandDocument_IdIn(Collection<UUID> brandDocumentIds);

    /** Tải tất cả media của nhiều cinema_documents trong một query (batch). */
    List<VerificationMedia> findAllByCinemaDocument_IdIn(Collection<UUID> cinemaDocumentIds);
}