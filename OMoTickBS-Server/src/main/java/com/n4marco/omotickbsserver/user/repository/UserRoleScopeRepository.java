package com.n4marco.omotickbsserver.user.repository;

import com.n4marco.omotickbsserver.user.entity.UserRoleScope;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface UserRoleScopeRepository extends JpaRepository<UserRoleScope, UUID> {

    List<UserRoleScope> findByUser_UserId(UUID userId);
}
