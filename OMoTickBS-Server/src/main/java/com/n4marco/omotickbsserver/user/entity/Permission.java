package com.n4marco.omotickbsserver.user.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * Đại diện cho một quyền trong hệ thống RBAC.
 *
 * <ul>
 *   <li>{@code resource} — tên tài nguyên viết HOA (ví dụ: {@code BRAND}, {@code CINEMA})</li>
 *   <li>{@code action}   — hành động viết HOA (ví dụ: {@code APPROVE}, {@code CREATE})</li>
 *   <li>{@code code}     — authority string viết thường dùng với {@code hasAuthority()}
 *       (ví dụ: {@code brand:approve}, {@code cinema:create})</li>
 *   <li>{@code description} — mô tả ngắn bằng tiếng Việt</li>
 * </ul>
 */
@Entity
@Table(name = "permissions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(of = "permissionId")
public class Permission {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "permission_id")
    private UUID permissionId;

    /** Tên tài nguyên — viết HOA (ví dụ: {@code BRAND}, {@code KYB}, {@code CINEMA}). */
    @Column(name = "resource", nullable = false, length = 50)
    private String resource;

    /** Hành động — viết HOA (ví dụ: {@code APPROVE}, {@code CREATE}, {@code READ}). */
    @Column(name = "action", nullable = false, length = 50)
    private String action;

    /**
     * Authority code — viết thường, format {@code resource:action}.
     * Dùng với Spring Security {@code hasAuthority('brand:approve')}.
     */
    @Column(name = "code", nullable = false, unique = true, length = 100)
    private String code;

    /** Mô tả ngắn bằng tiếng Việt. */
    @Column(name = "description")
    private String description;
}
