package com.n4marco.omotickbsserver.shared.entity;

import com.n4marco.omotickbsserver.user.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Nhật ký chuyển trạng thái cho Brand và Cinema (Polymorphic audit trail).
 * entity_type = "BRAND" | "CINEMA"
 */
@Entity
@Table(name = "status_action_logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(of = "id")
public class StatusActionLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Column(name = "entity_type", nullable = false, length = 50)
    private String entityType;

    @Column(name = "entity_id", nullable = false)
    private UUID entityId;

    @Column(name = "previous_status", length = 50)
    private String previousStatus;

    @Column(name = "next_status", nullable = false, length = 50)
    private String nextStatus;

    @Column(name = "action_description", columnDefinition = "TEXT")
    private String actionDescription;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "action_by")
    private User actionBy;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt;
}
