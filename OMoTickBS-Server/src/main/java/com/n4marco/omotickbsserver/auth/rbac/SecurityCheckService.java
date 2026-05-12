package com.n4marco.omotickbsserver.auth.rbac;

import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.exception.ErrorCode;
import com.n4marco.omotickbsserver.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Objects;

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

    private boolean isSuperAdmin(User user) {
        if (user == null) return false;
        return user.getAuthorities().stream()
                .anyMatch(a -> Objects.equals(a.getAuthority(), "ROLE_SUPER_ADMIN"));
    }

    public boolean hasBrandPermission(Long brandId, String permissionCode) {
        User user = getCurrentUser();
        if (user == null) throw new AppException(ErrorCode.FORBIDDEN);

        Collection<? extends GrantedAuthority> authorities = user.getAuthorities();

        // Kiểm tra quyền hành động (ví dụ: brand:update)
        boolean hasPermission = authorities.stream()
                .anyMatch(a -> Objects.equals(a.getAuthority(), permissionCode));

        // Kiểm tra phạm vi (Scope) (ví dụ: SCOPE_BRAND_10)
        boolean hasScope = authorities.stream()
                .anyMatch(a -> Objects.equals(a.getAuthority(), "SCOPE_BRAND_" + brandId));

        if (!hasPermission || !hasScope) throw new AppException(ErrorCode.FORBIDDEN);
        return true;
    }

    public boolean hasCinemaPermission(Long cinemaId, String permissionCode) {
        User user = getCurrentUser();
        if (user == null) throw new AppException(ErrorCode.FORBIDDEN);

        Collection<? extends GrantedAuthority> authorities = user.getAuthorities();

        // Kiểm tra quyền hành động (ví dụ: cinema:create)
        boolean hasPermission = authorities.stream()
                .anyMatch(a -> Objects.equals(a.getAuthority(), permissionCode));

        // Kiểm tra phạm vi (Scope) (ví dụ: SCOPE_CINEMA_10)
        boolean hasScope = authorities.stream()
                .anyMatch(a -> Objects.equals(a.getAuthority(), "SCOPE_CINEMA_" + cinemaId));

        if (!hasPermission || !hasScope) throw new AppException(ErrorCode.FORBIDDEN);
        return true;
    }
}
