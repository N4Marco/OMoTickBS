package com.n4marco.omotickbsserver.user.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "permissions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "permissionId")
public class Permission {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "permission_id")
    private UUID permissionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "permission_action", nullable = false, unique = true)
    private PermissionAction permissionAction;

    public enum PermissionAction {
        CREATE, READ, UPDATE, DELETE, APPROVE, REJECT
    }
}
