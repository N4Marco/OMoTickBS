package com.n4marco.omotickbsserver.user.repository;

import com.n4marco.omotickbsserver.user.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, UUID> {

    /**
     * Lấy role theo tên
     */
    Role findByRoleName(String roleName);
}
