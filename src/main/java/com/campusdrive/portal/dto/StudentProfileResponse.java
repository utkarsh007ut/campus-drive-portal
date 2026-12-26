package com.campusdrive.portal.dto;

import com.campusdrive.portal.entity.Student;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class StudentProfileResponse {
    private final Long id;
    private final String name;
    private final String email;
    private final Double cgpa;
    private final String skills;
    private final String branch;
    private final Integer graduationYear;
    private final Integer activeBacklogs;
    private final Integer historicalBacklogs;
    private final String qualifications;
    private final Long collegeId;
    private final String collegeName;

    // Professional profile
    private final String headline;
    private final String careerObjective;
    private final String contactEmail;
    private final String linkedinProfile;
    private final String githubProfile;
    private final String portfolioUrl;
    private final String preferredJobRoles;
    private final String preferredLocations;
    private final String preferredWorkMode;
    private final String preferredEmploymentType;
    private final LocalDateTime placementAvailabilityStart;
    private final String preferredWorkSchedule;

    // Academic (college-controlled)
    private final String enrollmentNumber;
    private final String specialization;
    private final Integer currentSemester;
    private final String academicVerificationStatus;
    private final Long academicVerifiedByCollegeId;
    private final LocalDateTime academicVerifiedAt;

    private final LocalDateTime updatedAt;

    public StudentProfileResponse(Student student) {
        this.id = student.getId();
        this.name = student.getName();
        this.email = student.getEmail();
        this.cgpa = student.getCgpa();
        this.skills = student.getSkills();
        this.branch = student.getBranch();
        this.graduationYear = student.getGraduationYear();
        this.activeBacklogs = student.getActiveBacklogs();
        this.historicalBacklogs = student.getHistoricalBacklogs();
        this.qualifications = student.getQualifications();
        this.collegeId = student.getCollege() != null ? student.getCollege().getId() : null;
        this.collegeName = student.getCollege() != null ? student.getCollege().getName() : null;
        this.headline = student.getHeadline();
        this.careerObjective = student.getCareerObjective();
        this.contactEmail = student.getContactEmail();
        this.linkedinProfile = student.getLinkedinProfile();
        this.githubProfile = student.getGithubProfile();
        this.portfolioUrl = student.getPortfolioUrl();
        this.preferredJobRoles = student.getPreferredJobRoles();
        this.preferredLocations = student.getPreferredLocations();
        this.preferredWorkMode = student.getPreferredWorkMode() != null ? student.getPreferredWorkMode().name() : null;
        this.preferredEmploymentType = student.getPreferredEmploymentType() != null ? student.getPreferredEmploymentType().name() : null;
        this.placementAvailabilityStart = student.getPlacementAvailabilityStart();
        this.preferredWorkSchedule = student.getPreferredWorkSchedule();
        this.enrollmentNumber = student.getEnrollmentNumber();
        this.specialization = student.getSpecialization();
        this.currentSemester = student.getCurrentSemester();
        this.academicVerificationStatus = student.getAcademicVerificationStatus();
        this.academicVerifiedByCollegeId = student.getAcademicVerifiedByCollegeId();
        this.academicVerifiedAt = student.getAcademicVerifiedAt();
        this.updatedAt = student.getUpdatedAt();
    }
}
