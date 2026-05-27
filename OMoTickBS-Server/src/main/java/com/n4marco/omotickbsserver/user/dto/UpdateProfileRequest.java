package com.n4marco.omotickbsserver.user.dto;

import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(

        @Size(min = 1, max = 100)
        String fullName,
        @Size(min = 1, max = 15)
        String phone,
        Boolean removeLogo
) {}
