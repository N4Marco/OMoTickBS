package com.n4marco.omotickbsserver.location.dto;

public record LocationResponse(
        String province
) {
    public static LocationResponse from(String province) {
        return new LocationResponse(
                province
        );
    }
}
