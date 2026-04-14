package com.n4marco.omotickbsserver.shared.entity;

import com.n4marco.omotickbsserver.brand.entity.BrandDocument;
import com.n4marco.omotickbsserver.cinema.entity.CinemaDocument;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Tệp đính kèm cho brand_documents hoặc cinema_documents.
 * Đúng một trong hai FK phải khác NULL (được enforce bởi DB CHECK constraint exactly_one_parent).
 */
@Entity
@Table(name = "verification_media")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(of = "id")
public class VerificationMedia {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "brand_document_id")
    private BrandDocument brandDocument;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cinema_document_id")
    private CinemaDocument cinemaDocument;

    @Column(name = "file_url", nullable = false, length = 500)
    private String fileUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "file_type", nullable = false,
            columnDefinition = "media_type_enum")
    private MediaType fileType;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt;
}
