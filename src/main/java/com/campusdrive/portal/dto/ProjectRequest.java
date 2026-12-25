package com.campusdrive.portal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class ProjectRequest {
    @NotBlank
    @Size(max = 255)
    private String title;

    @Size(max = 4000)
    private String description;

    @Size(max = 1000)
    private String technologiesUsed;

    @Size(max = 30)
    private String projectType;

    @Size(max = 4000)
    private String contribution;

    private LocalDate startDate;

    private LocalDate completionDate;

    @Size(max = 1000)
    private String githubUrl;

    @Size(max = 1000)
    private String liveDemoUrl;

    @Size(max = 30)
    private String status;
}
