package com.n4marco.omotickbsserver.location.dto;

/** Dto trả về khi chuyển lat long thành tên province */
public record LocationResponse(String province) {
    public static LocationResponse from(String province) {
        return new LocationResponse(province);
    }
}
