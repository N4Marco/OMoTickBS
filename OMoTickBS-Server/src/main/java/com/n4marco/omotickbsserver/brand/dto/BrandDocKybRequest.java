package com.n4marco.omotickbsserver.brand.dto;

import jakarta.validation.constraints.Size;

public record BrandDocKybRequest(
        @Size(min = 1, max = 100)
        String documentNumber,

        @Size(min = 1, max = 100)
        String legalRepresentativeName,

        @Size(min = 1, max = 50)
        String issueDate,

        @Size(min = 1, max = 50)
        String expiryDate,

        @Size(min = 1, max = 2000)
        String note
) {}
