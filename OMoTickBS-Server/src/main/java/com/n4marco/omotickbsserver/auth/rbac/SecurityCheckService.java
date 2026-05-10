package com.n4marco.omotickbsserver.auth.rbac;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.repository.BrandRepository;
import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.repository.CinemaRepository;
import com.n4marco.omotickbsserver.user.entity.User;
import com.n4marco.omotickbsserver.user.repository.UserRoleScopeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Collection;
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
                .anyMatch(a -> Objects.equals(a.getAuthority(), "ROLE_SUPER_ADMIN"));
    }

    public boolean isBrandOwner(UUID brandId) {
        User user = getCurrentUser();
        if (user == null) return false;

        return brandRepository.existsByBrandIdAndOwnerId(brandId, user.getUserId());
    }

    public boolean isBrandOwnerByCinema(UUID cinemaId) {
        User user = getCurrentUser();
        if (user == null) return false;

        return cinemaRepository.existsByCinemaIdAndBrand_Owner_UserId(cinemaId, user.getUserId());
    }

    public boolean hasBrandPermission(Long brandId, String permissionCode) {
        User user = getCurrentUser();
        if (user == null) return false;

        Collection<? extends GrantedAuthority> authorities = user.getAuthorities();

        // Kiểm tra quyền hành động (ví dụ: brand:approve)
        boolean hasPermission = authorities.stream()
                .anyMatch(a -> Objects.equals(a.getAuthority(), permissionCode));

        // Kiểm tra phạm vi (Scope) (ví dụ: SCOPE_BRAND_10)
        boolean hasScope = authorities.stream()
                .anyMatch(a -> Objects.equals(a.getAuthority(), "SCOPE_BRAND_" + brandId));

        // Nếu là Admin thì không cần check scope
        boolean isSuperAdmin = isSuperAdmin(user);

        return isSuperAdmin || (hasPermission && hasScope);
    }

    public boolean hasCinemaPermission(Long cinemaId, String permissionCode) {
        User user = getCurrentUser();
        if (user == null) return false;

        Collection<? extends GrantedAuthority> authorities = user.getAuthorities();

        // Kiểm tra quyền hành động (ví dụ: brand:approve)
        boolean hasPermission = authorities.stream()
                .anyMatch(a -> Objects.equals(a.getAuthority(), permissionCode));

        // Kiểm tra phạm vi (Scope) (ví dụ: SCOPE_BRAND_10)
        boolean hasScope = authorities.stream()
                .anyMatch(a -> Objects.equals(a.getAuthority(), "SCOPE_CINEMA_" + cinemaId));

        return hasPermission && hasScope;
    }
}
