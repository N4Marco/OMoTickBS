package com.n4marco.omotickbsserver.cinema.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CinemaDocKybRequest {
    @Size(min = 1, max = 100)
    private String documentNumber;

    @Size(min = 1, max = 100)
    private String legalRepresentativeName;

    @Size(min = 1, max = 50)
    private String issueDate;

    @Size(min = 1, max = 50)
    private String expiryDate;

    @Size(min = 1, max = 2000)
    private String note;

    private List<MultipartFile> newFiles;
    private List<UUID> retainedIds;
    private List<UUID> deletedIds;
}
