package com.n4marco.omotickbsserver.auth.rbac;

import com.n4marco.omotickbsserver.user.entity.User;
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

    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof User user) {
            return user;
        }
        return null;
    }

    public boolean hasBrandPermission(UUID brandId, String permissionCode) {
        User user = getCurrentUser();
        if (user == null) return false;

        Collection<? extends GrantedAuthority> authorities = user.getAuthorities();

        // Kiểm tra quyền hành động (ví dụ: brand:update)
        boolean hasPermission = (permissionCode == null) || authorities.stream()
                .anyMatch(a -> Objects.equals(a.getAuthority(), permissionCode));

        // Kiểm tra phạm vi (Scope) (ví dụ: SCOPE_BRAND_...)
        boolean hasScope = (brandId == null) || authorities.stream()
                .anyMatch(a -> Objects.equals(a.getAuthority(), "SCOPE_BRAND_" + brandId));

        return hasPermission && hasScope;
    }

    public boolean hasCinemaPermission(UUID cinemaId, String permissionCode) {
        User user = getCurrentUser();
        if (user == null) return false;

        if (cinemaId == null && permissionCode == null) return false;

        Collection<? extends GrantedAuthority> authorities = user.getAuthorities();

        // Kiểm tra quyền hành động (ví dụ: cinema:create)
        boolean hasPermission = (permissionCode == null) || authorities.stream()
                .anyMatch(a -> Objects.equals(a.getAuthority(), permissionCode));

        // Kiểm tra phạm vi (Scope) (ví dụ: SCOPE_CINEMA_...)
        boolean hasScope = (cinemaId == null) || authorities.stream()
                .anyMatch(a -> Objects.equals(a.getAuthority(), "SCOPE_CINEMA_" + cinemaId));

        return hasPermission && hasScope;
    }
}
