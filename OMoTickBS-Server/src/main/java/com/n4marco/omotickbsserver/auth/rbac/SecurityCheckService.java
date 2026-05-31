package com.n4marco.omotickbsserver.auth.rbac;

import com.n4marco.omotickbsserver.brand.entity.BrandStatus;
import com.n4marco.omotickbsserver.brand.repository.BrandRepository;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;
import com.n4marco.omotickbsserver.cinema.repository.CinemaRepository;
import com.n4marco.omotickbsserver.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Objects;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class SecurityCheckService {

    private final BrandRepository brandRepository;
    private final CinemaRepository cinemaRepository;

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

        if (hasPermission && hasScope) {
            return true;
        }

        // Hỗ trợ trường hợp Onboarding: Nếu Brand đang ở dạng DRAFT và người dùng hiện tại là Owner của Brand đó
        if (brandId != null) {
            return brandRepository.findById(brandId)
                    .map(brand -> brand.getStatus() == BrandStatus.DRAFT && brand.getOwner().getId().equals(user.getId()))
                    .orElse(false);
        }

        return false;
    }

    // Hàm này hơi đặc biệt chút vì phải cinema get ngược lên brand, rồi đến owner để check
    // Xử lý bằng viết query hoặc Transactional nhưng vì lượng record lấy lên chắc chắn là số ít (~1)
    // nên tiện nhất là đặt transactional readonly
    @Transactional(readOnly = true)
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

        if (hasPermission && hasScope) {
            return true;
        }

        // Hỗ trợ trường hợp Onboarding: Nếu Cinema đang ở dạng DRAFT và Brand sở hữu rạp này có Owner là người dùng hiện tại
        if (cinemaId != null) {
            return cinemaRepository.findById(cinemaId)
                    .map(cinema -> cinema.getStatus() == CinemaStatus.DRAFT && cinema.getBrand().getOwner().getId().equals(user.getId()))
                    .orElse(false);
        }

        return false;
    }
}
