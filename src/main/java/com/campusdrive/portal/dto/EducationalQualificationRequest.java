package com.campusdrive.portal.dto;

import com.campusdrive.portal.entity.EducationStatus;
import com.campusdrive.portal.entity.QualificationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class EducationalQualificationRequest {
    @NotNull
    private QualificationType qualificationType;

    @NotBlank
    @Size(max = 200)
    private String degreeTitle;

    @NotBlank
    @Size(max = 255)
    private String institutionName;

    @Size(max = 255)
    private String boardOrUniversity;

    @Size(max = 150)
    private String fieldOfStudy;

    private Integer startYear;

    private Integer completionYear;

    @NotNull
    private EducationStatus status;

    private BigDecimal percentage;

    private BigDecimal cgpa;

    private BigDecimal maxCgpa;

    @Size(max = 4000)
    private String description;
}
