package com.n4marco.omotickbsserver.user.repository;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.user.entity.Role;
import com.n4marco.omotickbsserver.user.entity.User;
import com.n4marco.omotickbsserver.user.entity.UserRoleScope;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface UserRoleScopeRepository extends JpaRepository<UserRoleScope, UUID> {

    List<UserRoleScope> findByUser_UserId(UUID userId);

    /**
     * Kiểm tra idempotency trước khi INSERT user_role_scopes mới.
     * Tránh vi phạm UNIQUE NULLS NOT DISTINCT (user_id, role_id, brand_id, cinema_id).
     */
    boolean existsByUser_UserIdAndRole_RoleNameAndBrand_BrandId(UUID userId, String roleName, UUID brandId);

    boolean existsByUserAndRoleAndBrandAndCinema(User user, Role role, Brand brand, Cinema cinema);

    /**
     * Kiểm tra user đã có scope brand nào chưa (brand_id IS NOT NULL).
     */
    boolean existsByUserAndBrandIsNotNull(User user);

    /**
     * Kiểm tra user đã có scope cinema nào chưa (cinema_id IS NOT NULL).
     */
    boolean existsByUserAndCinemaIsNotNull(User user);

}
