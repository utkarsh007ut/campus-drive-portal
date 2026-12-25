package com.campusdrive.portal.dto;

import com.campusdrive.portal.entity.CompensationPeriod;
import com.campusdrive.portal.entity.EmploymentType;
import com.campusdrive.portal.entity.WorkMode;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PublishJobRequest {
    @NotBlank
    @Size(max = 255)
    private String title;

    @Size(max = 4000)
    private String description;

    @Size(max = 4000)
    private String responsibilities;

    @Size(max = 4000)
    private String requirements;

    @Size(max = 2000)
    private String requiredQualifications;

    @Size(max = 1000)
    private String requiredSkills;

    @Size(max = 1000)
    private String preferredSkills;

    @Size(max = 255)
    private String location;

    private WorkMode workMode;
    private EmploymentType employmentType;

    @PositiveOrZero
    private Long minSalary;
    @PositiveOrZero
    private Long maxSalary;

    @Size(max = 10)
    private String salaryCurrency;

    private CompensationPeriod compensationPeriod;

    @PositiveOrZero
    private Long stipendAmount;

    @Positive
    private Integer numberOfVacancies;

    private LocalDateTime applicationDeadline;

    @Size(max = 2000)
    private String benefits;

    @Size(max = 2000)
    private String selectionProcess;

    @DecimalMin(value = "0.0")
    @DecimalMax(value = "10.0")
    private Double minCgpa;

    @Size(max = 500)
    private String eligibleBranches;

    @Min(1990)
    @Max(2100)
    private Integer eligibleGraduationYearMin;

    @Min(1990)
    @Max(2100)
    private Integer eligibleGraduationYearMax;

    @Min(0)
    private Integer maxActiveBacklogs;
}
