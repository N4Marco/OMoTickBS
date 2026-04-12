package com.n4marco.omotickbsserver.auth.dto;

import java.util.UUID;

/** Trả về sau khi đăng ký thành công. */
public record RegisterResponse(UUID userId, String email) {}
