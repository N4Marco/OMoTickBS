package com.n4marco.omotickbsserver.auth.dto;

import com.n4marco.omotickbsserver.user.entity.User;

import java.util.UUID;

/** Lightweight user projection returned to the client after login. */
public record UserDto(
        UUID id,
        String email,
        String fullName,
        String phoneNumber,
        String role,
        String avatarUrl
) {
    public static UserDto from(User user) {
        return new UserDto(
                user.getUserId(),
                user.getEmail(),
                user.getFullName(),
                user.getPhone(),
                user.getPrimaryRole(),
                user.getAvatarUrl()
        );
    }
}
