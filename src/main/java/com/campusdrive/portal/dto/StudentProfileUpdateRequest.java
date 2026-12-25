package com.campusdrive.portal.dto;

import com.campusdrive.portal.entity.EmploymentType;
import com.campusdrive.portal.entity.WorkMode;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class StudentProfileUpdateRequest {
    @Size(max = 150)
    private String fullName;

    @Size(max = 255)
    private String headline;

    @Size(max = 4000)
    private String careerObjective;

    @Size(max = 255)
    @Email
    private String contactEmail;

    @Size(max = 500)
    private String linkedinProfile;

    @Size(max = 500)
    private String githubProfile;

    @Size(max = 500)
    private String portfolioUrl;

    @Size(max = 500)
    private String preferredJobRoles;

    @Size(max = 500)
    private String preferredLocations;

    private WorkMode preferredWorkMode;

    private EmploymentType preferredEmploymentType;

    private LocalDateTime placementAvailabilityStart;

    @Size(max = 100)
    private String preferredWorkSchedule;
}
