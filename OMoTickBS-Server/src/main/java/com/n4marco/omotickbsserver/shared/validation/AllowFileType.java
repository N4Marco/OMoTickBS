package com.n4marco.omotickbsserver.shared.validation;

import lombok.Getter;

@Getter
public enum AllowFileType {
    ALL(""),
    JPG("image/jpeg"),
    PNG("image/png"),
    WEBP("image/webp");

    private final String mimeType;

    AllowFileType(String mimeType) {
        this.mimeType = mimeType;
    }

}
