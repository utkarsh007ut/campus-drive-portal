package com.campusdrive.portal.dto;

import com.campusdrive.portal.entity.*;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class JobResponse {
    private final Long id;
    private final Long campusDriveId;
    private final String companyName;
    private final String collegeName;
    private final String title;
    private final String description;
    private final String responsibilities;
    private final String requirements;
    private final String requiredQualifications;
    private final String requiredSkills;
    private final String preferredSkills;
    private final String location;
    private final WorkMode workMode;
    private final EmploymentType employmentType;
    private final Long minSalary;
    private final Long maxSalary;
    private final String salaryCurrency;
    private final CompensationPeriod compensationPeriod;
    private final Long stipendAmount;
    private final Integer numberOfVacancies;
    private final LocalDateTime applicationDeadline;
    private final String benefits;
    private final String selectionProcess;
    private final Double minCgpa;
    private final String eligibleBranches;
    private final Integer eligibleGraduationYearMin;
    private final Integer eligibleGraduationYearMax;
    private final Integer maxActiveBacklogs;
    private final JobStatus status;
    private final LocalDateTime publishedAt;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;
    private final LocalDateTime closedAt;

    public JobResponse(Job job) {
        this.id = job.getId();
        this.campusDriveId = job.getCampusDrive().getId();
        this.companyName = job.getCampusDrive().getCompany().getName();
        this.collegeName = job.getCampusDrive().getCollege().getName();
        this.title = job.getTitle();
        this.description = job.getDescription();
        this.responsibilities = job.getResponsibilities();
        this.requirements = job.getRequirements();
        this.requiredQualifications = job.getRequiredQualifications();
        this.requiredSkills = job.getRequiredSkills();
        this.preferredSkills = job.getPreferredSkills();
        this.location = job.getLocation();
        this.workMode = job.getWorkMode();
        this.employmentType = job.getEmploymentType();
        this.minSalary = job.getMinSalary();
        this.maxSalary = job.getMaxSalary();
        this.salaryCurrency = job.getSalaryCurrency();
        this.compensationPeriod = job.getCompensationPeriod();
        this.stipendAmount = job.getStipendAmount();
        this.numberOfVacancies = job.getNumberOfVacancies();
        this.applicationDeadline = job.getApplicationDeadline();
        this.benefits = job.getBenefits();
        this.selectionProcess = job.getSelectionProcess();
        this.minCgpa = job.getMinCgpa();
        this.eligibleBranches = job.getEligibleBranches();
        this.eligibleGraduationYearMin = job.getEligibleGraduationYearMin();
        this.eligibleGraduationYearMax = job.getEligibleGraduationYearMax();
        this.maxActiveBacklogs = job.getMaxActiveBacklogs();
        this.status = job.getStatus();
        this.publishedAt = job.getPublishedAt();
        this.createdAt = job.getCreatedAt();
        this.updatedAt = job.getUpdatedAt();
        this.closedAt = job.getClosedAt();
    }
}
