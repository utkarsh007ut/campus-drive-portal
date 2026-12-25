package com.campusdrive.portal.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AcademicProfileUpdateRequest {
    @Size(max = 100)
    private String enrollmentNumber;

    @Size(max = 100)
    private String branch;

    @Size(max = 100)
    private String specialization;

    private Integer graduationYear;

    private Integer currentSemester;

    private Double cgpa;

    private Integer activeBacklogs;

    private Integer historicalBacklogs;

    @Size(max = 1000)
    private String qualifications;

    @Size(max = 30)
    private String academicVerificationStatus;
}
