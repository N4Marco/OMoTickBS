package com.n4marco.omotickbsserver.user.dto;

import com.n4marco.omotickbsserver.shared.util.NormalizeUtil;
import com.n4marco.omotickbsserver.user.entity.User;
import com.n4marco.omotickbsserver.user.entity.UserRoleScope;
import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.user.entity.Permission;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record UserProfileManagerResponse(
        UUID id,
        String email,
        String fullName,
        String phone,
        String avatarUrl,
        boolean isActive,
        OffsetDateTime createdAt,
        List<UPDRoleScopeDto> scopes
) {

    public static UserProfileManagerResponse from(User user) {
        return new UserProfileManagerResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getPhone(),
                user.getAvatarUrl(),
                user.isActive(),
                user.getCreatedAt(),
                NormalizeUtil.mapList(user.getUserRoleScopes(), UPDRoleScopeDto::from)
        );
    }
}

record UPDRoleScopeDto(
        String roleName,
        String roleDescription,
        List<UPDPermissionDto> permissions,
        UPDBrandDto brand,
        UPDCinemaDto cinema
) {
    public static UPDRoleScopeDto from(UserRoleScope scope) {
        return new UPDRoleScopeDto(
                scope.getRole().getRoleName(),
                scope.getRole().getDescription(),
                NormalizeUtil.mapList(scope.getRole().getPermissions(), UPDPermissionDto::from),
                scope.getBrand() != null ? UPDBrandDto.from(scope.getBrand()) : null,
                scope.getCinema() != null ? UPDCinemaDto.from(scope.getCinema()) : null
        );
    }
}

record UPDPermissionDto(
        String code,
        String description
) {
    public static UPDPermissionDto from(Permission permission) {
        return new UPDPermissionDto(
                permission.getCode(),
                permission.getDescription()
        );
    }
}

record UPDBrandDto(
        UUID id,
        String name,
        String logoUrl
) {
    public static UPDBrandDto from(Brand brand) {
        return new UPDBrandDto(
                brand.getId(),
                brand.getName(),
                brand.getLogoUrl()
        );
    }
}

record UPDCinemaDto(
        UUID id,
        String name,
        String logoUrl
) {
    public static UPDCinemaDto from(Cinema cinema) {
        return new UPDCinemaDto(
                cinema.getId(),
                cinema.getName(),
                cinema.getLogoUrl()
        );
    }
}
