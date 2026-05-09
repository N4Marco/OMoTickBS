package com.n4marco.omotickbsserver.auth.dto;

/** Trả về sau khi login thành công hoặc làm mới token. */
public record AuthTokenResponse(String accessToken, UserDto user) {

    /** Chỉ trả về khi login. */
    public static AuthTokenResponse withUser(String accessToken, UserDto user) {
        return new AuthTokenResponse(accessToken, user);
    }

    /** Làm mới chỉ trả về accessToken — UserDto là null. */
    public static AuthTokenResponse accessOnly(String accessToken) {
        return new AuthTokenResponse(accessToken, null);
    }
}
