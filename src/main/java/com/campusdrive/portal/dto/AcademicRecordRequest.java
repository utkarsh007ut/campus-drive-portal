package com.campusdrive.portal.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class AcademicRecordRequest {
    @NotNull
    private Integer semester;

    private Integer academicYear;

    @Size(max = 100)
    private String qualification;

    @Size(max = 255)
    private String institution;

    private BigDecimal cgpa;

    private BigDecimal sgpa;

    private BigDecimal percentage;

    @Min(0)
    private Integer backlogs;

    private Integer subjectsPassed;

    private Integer subjectsTotal;

    @Size(max = 30)
    private String verificationStatus;
}
