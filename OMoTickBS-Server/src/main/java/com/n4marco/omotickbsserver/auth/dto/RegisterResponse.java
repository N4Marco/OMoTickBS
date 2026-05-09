package com.n4marco.omotickbsserver.auth.dto;

import com.n4marco.omotickbsserver.user.entity.User;

import java.util.UUID;

/** Trả về sau khi đăng ký thành công. */
public record RegisterResponse(UUID userId, String email) {
    public static RegisterResponse from(User user) {
        return new RegisterResponse(user.getUserId(), user.getEmail());
    }
}
