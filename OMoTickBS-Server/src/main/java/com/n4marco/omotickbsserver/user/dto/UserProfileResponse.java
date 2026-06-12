package com.n4marco.omotickbsserver.user.dto;

import com.n4marco.omotickbsserver.user.entity.User;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Phản hồi thông tin hồ sơ cá nhân của người dùng hiện tại.
 */
public record UserProfileResponse(
        UUID id,
        String email,
        String fullName,
        String phone,
        String avatarUrl,
        boolean isActive,
        OffsetDateTime createdAt
) {

    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getPhone(),
                user.getAvatarUrl(),
                user.isActive(),
                user.getCreatedAt()
        );
    }
}
