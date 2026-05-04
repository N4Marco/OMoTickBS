package com.n4marco.omotickbsserver.user.entity;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Maps a user to a role within an optional scope (brand or cinema).
 * NULL brand + NULL cinema = platform-level scope (SUPER_ADMIN, MEMBER).
 */
@Entity
@Table(name = "user_role_scopes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "userRoleScopesId")
public class UserRoleScope {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "user_role_scopes_id")
    private UUID userRoleScopesId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    /** NULL = platform-level (no brand constraint). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "brand_id")
    private Brand brand;

    /** NULL = brand-level or platform-level (no cinema constraint). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cinema_id")
    private Cinema cinema;

    @CreationTimestamp
    @Column(name = "assigned_at", updatable = false)
    private OffsetDateTime assignedAt;
}
