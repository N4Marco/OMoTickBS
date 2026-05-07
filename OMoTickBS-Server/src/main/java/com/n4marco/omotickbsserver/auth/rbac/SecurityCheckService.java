package com.n4marco.omotickbsserver.auth.rbac;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.repository.BrandRepository;
import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.repository.CinemaRepository;
import com.n4marco.omotickbsserver.user.entity.User;
import com.n4marco.omotickbsserver.user.repository.UserRoleScopeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class SecurityCheckService {

    private final BrandRepository brandRepository;
    private final CinemaRepository cinemaRepository;
    private final UserRoleScopeRepository userRoleScopeRepository;

    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof User user) {
            return user;
        }
        return null;
    }

    private boolean isSuperAdmin(User user) {
        if (user == null) return false;
        return user.getAuthorities().stream()
                .anyMatch(a ->
                        Objects.equals(a.getAuthority(), "ROLE_SUPER_ADMIN")
                );
    }

    public boolean isBrandOwnerOrAdmin(UUID brandId) {
        User user = getCurrentUser();
        if (user == null) return false;

        if (isSuperAdmin(user)) return true;

        Brand brand = brandRepository.findById(brandId).orElse(null);
        if (brand != null && brand.getOwner() != null &&
                brand.getOwner().getUserId().equals(user.getUserId())
        ) {
            return true;
        }

        return userRoleScopeRepository.existsByUser_UserIdAndRole_RoleNameAndBrand_BrandId(
                user.getUserId(), "BRAND_ADMIN", brandId
        );
    }

    public boolean isBrandOwner(UUID brandId) {
        User user = getCurrentUser();
        if (user == null) return false;

        if (isSuperAdmin(user)) return true;

        Brand brand = brandRepository.findById(brandId).orElse(null);
        return brand != null && brand.getOwner() != null &&
                brand.getOwner().getUserId().equals(user.getUserId());
    }

    public boolean isCinemaOwnerOrAdmin(UUID cinemaId) {
        User user = getCurrentUser();
        if (user == null) return false;

        if (isSuperAdmin(user)) return true;

        Cinema cinema = cinemaRepository.findById(cinemaId).orElse(null);
        if (cinema == null || cinema.getBrand() == null) return false;

        UUID brandId = cinema.getBrand().getBrandId();

        if (cinema.getBrand().getOwner() != null &&
                cinema.getBrand().getOwner().getUserId().equals(user.getUserId())
        ) {
            return true;
        }

        return userRoleScopeRepository.existsByUser_UserIdAndRole_RoleNameAndBrand_BrandId(
                user.getUserId(), "BRAND_ADMIN", brandId
        );
    }

    public boolean isCinemaOwner(UUID cinemaId) {
        User user = getCurrentUser();
        if (user == null) return false;

        if (isSuperAdmin(user)) return true;

        Cinema cinema = cinemaRepository.findById(cinemaId).orElse(null);
        if (cinema == null || cinema.getBrand() == null) return false;
        return cinema.getBrand().getOwner() != null &&
                cinema.getBrand().getOwner().getUserId().equals(user.getUserId());
    }
}
