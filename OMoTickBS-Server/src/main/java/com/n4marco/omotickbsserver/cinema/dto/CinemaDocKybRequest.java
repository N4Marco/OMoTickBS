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
    @Size(max = 100)
    private String documentNumber;

    @Size(max = 100)
    private String legalRepresentativeName;

    @Size(max = 50)
    private String issueDate;

    @Size(max = 50)
    private String expiryDate;

    @Size(max = 2000)
    private String note;

    private List<MultipartFile> newFiles;
    private List<UUID> retainedIds;
    private List<UUID> deletedIds;
}
